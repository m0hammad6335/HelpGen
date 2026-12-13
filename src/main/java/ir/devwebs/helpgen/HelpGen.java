package ir.devwebs.helpgen;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import static ir.devwebs.helpgen.Data.*;
import ir.devwebs.helpgen.ui.HelpGenMenu;
import ir.devwebs.helpgen.ui.ConfigMenu;

public final class HelpGen extends JavaPlugin implements Listener {
    Sessions sessions;
    YamlConfiguration state;
    Admin admin;
    HelpGenMenu dashboard;
    ConfigMenu configMenu;
    final Map<UUID,String> prompts=new java.util.concurrent.ConcurrentHashMap<>();
    final Map<UUID,Inventory> menus=new HashMap<>();
    final Map<UUID,String> rewards=new HashMap<>();
    public void onEnable(){
        saveDefaultConfig();admin=new Admin(this);sessions=new Sessions(this);dashboard=new HelpGenMenu(this);configMenu=new ConfigMenu(this);
        state=new YamlConfiguration();
        try{File f=new File(getDataFolder(),"players.yml");if(f.exists())state.load(f);admin.validate(getConfig());}
        catch(Exception ex){throw new IllegalStateException("Invalid HelpGen data",ex);}
        Bukkit.getPluginManager().registerEvents(this,this);
        Bukkit.getPluginManager().registerEvents(sessions,this);
        Bukkit.getScheduler().runTaskTimer(this,()->{
            for(UUID id:new ArrayList<>(sessions.active.keySet())){
                Player p=Bukkit.getPlayer(id);if(p==null)continue;
                try{sessions.tick(p,sessions.active.get(id));}catch(Exception ex){sessions.stop(p,false);p.sendMessage("HelpGen: "+ex.getMessage());getLogger().warning(ex.toString());}
            }
        },1,1);
    }
    public void onDisable(){if(sessions!=null)for(Player p:Bukkit.getOnlinePlayers()){Sessions.Run r=sessions.active.get(p.getUniqueId());if(r!=null)r.preview=false;sessions.stop(p,false);}}
    void persist(){atomic(state,new File(getDataFolder(),"players.yml"));}
    static void atomic(YamlConfiguration config,File file){
        try{File temp=File.createTempFile("helpgen",".tmp",file.getParentFile());config.save(temp);
            try{Files.move(temp.toPath(),file.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(temp.toPath(),file.toPath(),StandardCopyOption.REPLACE_EXISTING);}
        }catch(IOException e){throw new IllegalStateException(e);}
    }
    static String join(String[] a,int i){return String.join(" ",Arrays.copyOfRange(a,i,a.length));}
    static void button(Player p,String label,String cmd){
        net.md_5.bungee.api.chat.TextComponent c=new net.md_5.bungee.api.chat.TextComponent("["+label+"]");
        c.setClickEvent(new net.md_5.bungee.api.chat.ClickEvent(net.md_5.bungee.api.chat.ClickEvent.Action.RUN_COMMAND,cmd));p.spigot().sendMessage(c);
    }
    public boolean onCommand(CommandSender sender,Command c,String label,String[] a){
        try{
            if(c.getName().equalsIgnoreCase("helpgen")){
                if(a.length==0){
                    require(sender instanceof Player,"Player only");
                    dashboard.openAdmin((Player)sender);return true;
                }
                if(a.length==1&&a[0].equalsIgnoreCase("config")){
                    require(sender instanceof Player,"Player only");
                    configMenu.show((Player)sender,"");return true;
                }
                if(a.length==3&&a[0].equalsIgnoreCase("config")&&a[1].equalsIgnoreCase("browse")){
                    require(sender instanceof Player,"Player only");
                    configMenu.show((Player)sender,a[2]);return true;
                }
                if(a.length==1&&a[0].equalsIgnoreCase("help")){
                    require(sender instanceof Player,"Player only");
                    dashboard.openHelp((Player)sender,new ArrayList<String>(keys(getConfig(),"tutorials")),new ArrayList<String>(keys(getConfig(),"guides")));return true;
                }
                admin.run(sender,a);return true;
            }
            require(sender instanceof Player,"Player only");Player p=(Player)sender;
            boolean tour=c.getName().equalsIgnoreCase("tutorial");
            String action=a.length==0?"":a[0];
            if(action.equals("leave"))sessions.stop(p,false);
            else if(tour&&action.equals("claim"))claim(p);
            else if(!tour&&Arrays.asList("next","retry","skip").contains(action))sessions.action(p,action);
            else if(!tour&&action.isEmpty()&&getConfig().getString("empty-help","main").equals("list")){
                for(String g:keys(getConfig(),"guides"))button(p,g,"/helpgen:help "+g);
            }else if(!tour&&action.isEmpty()&&getConfig().getString("empty-help","main").equals("server"))p.performCommand("bukkit:help");
            else sessions.start(p,tour,action.isEmpty()?getConfig().getString(tour?"default-tutorial":"default-guide","main"):action,null,1,false);
        }catch(Exception ex){sender.sendMessage(ChatColor.RED+"HelpGen: "+(ex instanceof IndexOutOfBoundsException?"Missing argument. See /helpgen config":ex.getMessage()));}
        return true;
    }
    void reward(Player p,String id,ConfigurationSection cfg){
        String root=p.getUniqueId().toString(),done=root+".completed."+id;
        if(state.getBoolean(done)&&!cfg.getBoolean("reward.repeat"))return;
        String batch=root+".pending."+UUID.randomUUID();
        for(String slot:keys(cfg,"reward.items"))state.set(batch+".items."+slot,cfg.getItemStack("reward.items."+slot));
        state.set(batch+".money",cfg.getDouble("reward.money"));state.set(done,true);persist();
        claim(p);p.sendMessage(color(cfg.getString("reward.text","").replace("/n","\n")));
    }
    void claim(Player p){
        String pending=p.getUniqueId()+".pending";
        for(String key:new ArrayList<>(keys(state,pending))){
            String k=pending+"."+key;
            for(String slot:new ArrayList<>(keys(state,k+".items"))){
                String path=k+".items."+slot;ItemStack item=state.getItemStack(path);
                if(item==null)continue;
                Map<Integer,ItemStack> left=p.getInventory().addItem(item.clone());
                state.set(path,left.get(0));p.saveData();persist();
            }
            double amount=state.getDouble(k+".money");
            if(amount>0){
                try{
                    Class<?> econ=Class.forName("net.milkbowl.vault.economy.Economy");
                    org.bukkit.plugin.RegisteredServiceProvider<?> service=Bukkit.getServicesManager().getRegistration(econ);
                    require(service!=null,"No Vault economy provider");
                    Object result=econ.getMethod("depositPlayer",OfflinePlayer.class,double.class).invoke(service.getProvider(),p,amount);
                    require(Boolean.TRUE.equals(result.getClass().getMethod("transactionSuccess").invoke(result)),"Payment declined");
                    state.set(k+".money",0);persist();
                }catch(Exception e){p.sendMessage("Payment pending: /tutorial claim");getLogger().warning("Pending payment for "+p.getUniqueId()+": "+e);}
            }
            if(keys(state,k+".items").isEmpty()&&state.getDouble(k+".money")==0)state.set(k,null);
            else p.sendMessage("Remaining rewards: /tutorial claim");
        }
        persist();
    }
    static ItemStack icon(Material mat,String name){
        ItemStack item=new ItemStack(mat);ItemMeta m=item.getItemMeta();m.setDisplayName(name);item.setItemMeta(m);return item;
    }
    void menu(Player p){
        dashboard.openAdmin(p);
    }
    void editorMenu(Player p,boolean tutorial,String id){
        List<String> order=getConfig().getStringList((tutorial?"tutorials.":"guides.")+id+".order");
        dashboard.openEditor(p,tutorial,id,order);
    }
    void rewardMenu(Player p,String id){
        Inventory inv=Bukkit.createInventory(null,27,"HelpGen rewards");
        for(int i=0;i<18;i++)inv.setItem(i,getConfig().getItemStack("tutorials."+id+".reward.items."+(i+1)));
        inv.setItem(22,icon(Material.GOLD_INGOT,"Set money"));p.openInventory(inv);menus.put(p.getUniqueId(),inv);rewards.put(p.getUniqueId(),id);
    }
    void prompt(Player p,String prefix,String hint){p.closeInventory();prompts.put(p.getUniqueId(),prefix);p.sendMessage(hint+" | cancel");}
    @EventHandler public void click(InventoryClickEvent e){
        Player p=(Player)e.getWhoClicked();Inventory inv=menus.get(p.getUniqueId());
        if(inv==null||!inv.equals(e.getView().getTopInventory()))return;
        e.setCancelled(true);if(!p.hasPermission("helpgen.admin"))return;
        String id=rewards.get(p.getUniqueId());int slot=e.getRawSlot();
        if(id!=null){
            if(slot==22)prompt(p,"scene reward "+id+" money ","Amount");
            else if(slot>=0&&slot<18){
                ItemStack held=p.getItemInHand();
                String[] args={"scene","reward",id,"item",String.valueOf(slot+1),e.isRightClick()?"clear":"hand"};
                onCommand(p,getCommand("helpgen"),"helpgen",args);
                inv.setItem(slot,getConfig().getItemStack("tutorials."+id+".reward.items."+(slot+1)));
            }return;
        }
        String[] prefixes={"scene ","helper ","config get ","config set "};
        if(slot>=0&&slot<4)prompt(p,prefixes[slot],"/HelpGen "+prefixes[slot]+"<arguments>");
        else if(slot==4||slot==5)p.performCommand(slot==4?"helpgen undo":"helpgen config reload");
    }
    @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().equals(menus.get(e.getWhoClicked().getUniqueId())))e.setCancelled(true);}
    @EventHandler public void close(InventoryCloseEvent e){menus.remove(e.getPlayer().getUniqueId());rewards.remove(e.getPlayer().getUniqueId());}
    @EventHandler public void chat(AsyncPlayerChatEvent e){
        String prefix=prompts.remove(e.getPlayer().getUniqueId());if(prefix==null)return;e.setCancelled(true);
        String entry=e.getMessage();if(!entry.equalsIgnoreCase("cancel"))Bukkit.getScheduler().runTask(this,()->e.getPlayer().performCommand("helpgen "+prefix+entry));
    }
    @EventHandler public void quit(PlayerQuitEvent e){prompts.remove(e.getPlayer().getUniqueId());}
    @EventHandler public void wand(PlayerInteractEvent e){admin.wand(e);}
    public List<String> onTabComplete(CommandSender s,Command c,String l,String[] a){return admin.complete(s,c.getName(),a);}
}
