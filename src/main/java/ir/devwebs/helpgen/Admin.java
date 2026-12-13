package ir.devwebs.helpgen;

import java.io.File;
import java.util.*;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.*;
import org.bukkit.configuration.file.*;
import org.bukkit.entity.*;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import static ir.devwebs.helpgen.Data.*;

final class Admin {
    final HelpGen p;
    String previous,owner,after;
    Admin(HelpGen p){this.p=p;}
    Player player(CommandSender s){require(s instanceof Player,"Player only");return (Player)s;}
    void run(CommandSender s,String[] a)throws Exception{
        require(s.hasPermission("helpgen.admin"),"Permission denied");
        if(a.length==0||(a.length==1&&a[0].equals("config"))){p.menu(player(s));return;}
        File file=new File(p.getDataFolder(),"config.yml");
        YamlConfiguration c=new YamlConfiguration();
        String before=p.getConfig().saveToString();c.loadFromString(before);
        String group=a[0].equals("scence")?"scene":a[0];
        if(group.equals("undo")){
            require(previous!=null&&s.getName().equals(owner)&&before.equals(after),"No reversible change");c.loadFromString(previous);
        }else if(group.equals("config")){
            String op=a[1];
            if(op.equals("get")){s.sendMessage(a[2]+" = "+c.get(a[2]));return;}
            if(op.equals("reload")){c.load(file);}
            else if(op.equals("set")){
                YamlConfiguration value=new YamlConfiguration();value.loadFromString("value: "+HelpGen.join(a,3));c.set(a[2],value.get("value"));
            }else throw new IllegalArgumentException("Use get, set or reload");
        }else{
            require(group.equals("scene")||group.equals("helper"),"Use scene, helper, config or undo");
            boolean tour=group.equals("scene");
            String op=a[1],name=a.length>2?id(a[2]):"main",root=(tour?"tutorials.":"guides.")+name;
            if(op.equals("editor")||op.equals("edtior")){
                p.editorMenu(player(s),tour,name);
                return;
            }
            if(op.equals("create")){require(!c.contains(root),"Already exists");c.set(root+".order",new ArrayList<String>());}
            else{
                require(c.isConfigurationSection(root),"Unknown ID: "+name);
                List<String> order=c.getStringList(root+".order");
                if(op.equals("delete")){
                    require(a.length==4&&a[3].equals("confirm"),"Repeat with confirm to delete "+name);
                    c.set(root,null);
                }else if(op.equals("reward")&&tour){
                    if(a.length==3){p.rewardMenu(player(s),name);return;}
                    String reward=root+".reward.";
                    switch(a[3]){
                    case "text":c.set(reward+"text",HelpGen.join(a,4));break;
                    case "money":double n=Double.parseDouble(a[4]);require(Double.isFinite(n)&&n>=0,"Invalid amount");c.set(reward+"money",n);break;
                    case "item":
                        int slot=Integer.parseInt(a[4]);require(slot>=1&&slot<=18,"Slot 1-18");
                        require(a[5].equals("hand")||a[5].equals("clear"),"Use hand or clear");
                        c.set(reward+"items."+slot,a[5].equals("hand")?player(s).getItemInHand().clone():null);break;
                    default:throw new IllegalArgumentException("Use text, money or item");
                    }
                }else if(op.equals("npc")&&!tour){
                    if(a[3].equals("mode")){
                        String mode=a[4].toLowerCase(Locale.ROOT);
                        require(Arrays.asList("view","spect","npc","trail").contains(mode),"Modes: view, spect, npc, trail");
                        c.set(root+".mode",mode);
                    }else if(a[3].equals("view")&&a.length>=6){
                        String axis=a[4].toLowerCase(Locale.ROOT);
                        require(Arrays.asList("forward","side","up").contains(axis),"View axes: forward, side, up");
                        double value=Double.parseDouble(a[5]);require(Double.isFinite(value)&&Math.abs(value)<=32,"View offset must be between -32 and 32");
                        String setting=axis.equals("forward")?"distance":axis.equals("up")?"height":"side";
                        c.set(root+".view."+setting,value);
                    }else if(a[3].equals("name")){
                        c.set(root+".npc.name",HelpGen.join(a,4));
                    }else if(a[3].equals("pose")){
                        String pose=a[4].toLowerCase(Locale.ROOT);
                        require(Arrays.asList("standing","sneaking","sitting","sleeping","swimming","fall_flying","spin_attack","long_jumping","dying").contains(pose),"Pose: standing, sneaking, sitting, sleeping, swimming, fall_flying, spin_attack, long_jumping, dying");
                        c.set(root+".npc.pose",pose);
                    }else if(a[3].equals("option")&&a.length>=6){
                        String option=a[4].toLowerCase(Locale.ROOT),value=HelpGen.join(a,5),path=root+".npc."+option;
                        require(Arrays.asList("name-visible","ai","gravity","invulnerable","silent","collidable","glowing","baby","profession").contains(option),"NPC options: name-visible, ai, gravity, invulnerable, silent, collidable, glowing, baby, profession");
                        if(Arrays.asList("name-visible","ai","gravity","invulnerable","silent","collidable","glowing","baby").contains(option)){
                            require(value.equalsIgnoreCase("true")||value.equalsIgnoreCase("false"),"Expected true or false");
                            c.set(path,Boolean.parseBoolean(value));
                        }else c.set(path,value.toUpperCase(Locale.ROOT));
                    }else if(a[3].equals("position")&&a.length>=6){
                        String option=a[4].toLowerCase(Locale.ROOT),value=a[5],path=root+".npc.position."+option;
                        if(option.equals("anchor"))require(Arrays.asList("stage","player","front","side").contains(value.toLowerCase(Locale.ROOT)),"Anchors: stage, player, front, side");
                        else if(option.equals("facing"))require(Arrays.asList("player","stage","fixed").contains(value.toLowerCase(Locale.ROOT)),"Facing: player, stage, fixed");
                        else require(Arrays.asList("x","y","z","forward","side","yaw","pitch").contains(option),"Position options: anchor, facing, x, y, z, forward, side, yaw, pitch");
                        if(option.equals("anchor")||option.equals("facing"))c.set(path,value.toLowerCase(Locale.ROOT));
                        else {double number=Double.parseDouble(value);require(Double.isFinite(number)&&Math.abs(number)<=128,"Position value must be within -128 and 128");c.set(path,number);}
                    }else if(a[3].equals("scale")){double scale=Double.parseDouble(a[4]);require(Double.isFinite(scale)&&scale>0&&scale<=10,"Scale must be above 0 and at most 10");c.set(root+".npc.scale",scale);c.set(root+".scale",scale);}
                    else{require(a[3].equals("type"),"Use type or scale");
                        List<String> types=new ArrayList<>();for(EntityType t:EntityType.values())if(t.isAlive()&&t.isSpawnable())types.add(t.name());
                        if(a[4].equals("list")){s.sendMessage(types.toString());return;}
                        String type=a[4].toUpperCase(Locale.ROOT);require(types.contains(type),"Unavailable type");c.set(root+".npc.type",type);c.set(root+".type",type);}
                }else if(op.equals("info")){
                    String path=a.length>3?root+".stages."+id(a[3]):root;
                    require(c.isConfigurationSection(path),"Unknown stage");s.sendMessage(c.getConfigurationSection(path).getValues(true).toString());
                    if(s instanceof Player)HelpGen.button(player(s),"Editor","/helpgen "+group+" editor "+name);return;
                }else if(op.equals("preview")){
                    p.sessions.start(player(s),tour,name,a.length>3?id(a[3]):null,a.length>4?Integer.parseInt(a[4]):1,true);return;
                }else{
                    String stage=id(a[3]),k=root+".stages."+stage;
                    if(op.equals("add")){
                        require(!order.contains(stage),"Stage already exists");if(!tour)require(Integer.parseInt(a[4])==order.size()+1,"Next number: "+(order.size()+1));
                        order.add(stage);c.createSection(k);
                    }else{
                        require(order.contains(stage),"Unknown stage: "+stage);
                        if(op.equals("remove")){
                            if(a.length>4)require(Integer.parseInt(a[4])==order.indexOf(stage)+1,"Wrong number");
                            order.remove(stage);c.set(k,null);
                        }else{
                            require(op.equals("edit"),"Use add, remove, edit, info or preview");String field=a[4];
                            if(field.equals("loc")){
                                String pos=a.length==5?pack(player(s).getLocation()):HelpGen.join(a,5);loc(pos);c.set(k+".loc",pos);
                            }else if(field.equals("order")||(!tour&&field.matches("[0-9]+"))){
                                int index=Integer.parseInt(field.equals("order")?a[5]:field)-1;require(index>=0&&index<order.size(),"Invalid stage number");
                                if(tour){order.remove(stage);order.add(index,stage);}else{Collections.swap(order,order.indexOf(stage),index);s.sendMessage("Review paths: "+order);}
                            }else if(tour&&(field.equals("locframe")||field.equals("text"))){
                                boolean frame=field.equals("locframe");String list=k+(frame?".frames":".texts");
                                int size=keys(c,list).size(),i=Integer.parseInt(a[5]),duration=ticks(a[6]);
                                require(i>=1&&i<=size+(duration==0?0:1),"Expected existing number or next "+(size+1));
                                if(duration==0){
                                    for(int j=i;j<size;j++){
                                        Map<String,Object> values=c.getConfigurationSection(list+"."+(j+1)).getValues(false);
                                        c.set(list+"."+j,null);c.createSection(list+"."+j,values);}
                                    c.set(list+"."+size,null);
                                }else{
                                    c.set(list+"."+i+".seconds",a[6]);
                                    c.set(list+"."+i+(frame?".loc":".message"),frame?pack(player(s).getLocation()):HelpGen.join(a,7));
                                }
                            }else if(tour&&field.equals("frame")){
                                String type=a[a.length-1];require(TYPES.contains(type)||type.equals("default"),"Types: "+TYPES);
                                String target=k;if(a.length==7){target+=".frames."+Integer.parseInt(a[5]);require(c.contains(target),"Unknown frame");}
                                c.set(target+".type",type.equals("default")?null:type);
                            }else if(!tour&&field.equals("wand")){
                                ItemStack item=HelpGen.icon(Material.BLAZE_ROD,name+" - "+stage+" wand");
                                ItemMeta meta=item.getItemMeta();meta.setLore(Arrays.asList("Left: add | Sneak-left: undo","Right: preview","HelpGen "+name+" "+stage));item.setItemMeta(meta);
                                item.addUnsafeEnchantment(org.bukkit.enchantments.Enchantment.DURABILITY,1);
                                require(player(s).getInventory().firstEmpty()>=0,"Inventory full");player(s).getInventory().addItem(item);return;
                            }else throw new IllegalArgumentException("Unknown field: "+field);
                        }
                    }
                    c.set(root+".order",order);
                }
            }
        }
        validate(c);HelpGen.atomic(c,file);p.reloadConfig();
        if(group.equals("undo"))previous=null;else{previous=before;owner=s.getName();after=p.getConfig().saveToString();}
        s.sendMessage("HelpGen saved.");
    }
    void validate(ConfigurationSection c){
        for(String group:Arrays.asList("tutorials","guides")){
            require(c.isConfigurationSection(group),"Missing "+group);
            for(String name:keys(c,group)){
                String root=group+"."+id(name);require(c.isList(root+".order"),root+".order");
                if(group.equals("guides")){
                    String mode=c.getString(root+".mode","npc").toLowerCase(Locale.ROOT);
                    require(Arrays.asList("view","spect","npc","trail").contains(mode),root+".mode");
                    for(String setting:Arrays.asList("lock-position","allow-look")){
                        String path=root+".spect."+setting;
                        require(!c.contains(path)||c.isBoolean(path),path+" must be true or false");
                    }
                    double scale=c.getDouble(root+".scale",.7);
                    require(Double.isFinite(scale)&&scale>0&&scale<=10,root+".scale");
                    for(String setting:Arrays.asList("distance","side","height")){
                        double offset=c.getDouble(root+".view."+setting,setting.equals("distance")?1.6:0);
                        require(Double.isFinite(offset)&&Math.abs(offset)<=32,root+".view."+setting);
                    }
                    String viewPreset=c.getString(root+".view.preset","front").toLowerCase(Locale.ROOT);
                    require(Arrays.asList("front","behind","left","right","overhead","shoulder_left","shoulder_right","orbit","offset").contains(viewPreset),root+".view.preset");
                    String viewAnchor=c.getString(root+".view.anchor","stage").toLowerCase(Locale.ROOT);
                    require(Arrays.asList("player","stage","npc").contains(viewAnchor),root+".view.anchor");
                    if(c.contains(root+".view.allow-look"))require(c.isBoolean(root+".view.allow-look"),root+".view.allow-look must be true or false");
                    String viewFacing=c.getString(root+".view.facing","player").toLowerCase(Locale.ROOT);
                    require(Arrays.asList("player","forward","fixed").contains(viewFacing),root+".view.facing");
                    double smoothing=c.getDouble(root+".view.smoothing",.35);
                    require(Double.isFinite(smoothing)&&smoothing>=0&&smoothing<=1,root+".view.smoothing");
                    for(String key:Arrays.asList("distance","height","side","shoulder-offset","shoulder-forward","orbit.radius","orbit.degrees-per-second","orbit.start-angle")){
                        double value=c.getDouble(root+".view."+key,0);
                        require(Double.isFinite(value)&&Math.abs(value)<=128,root+".view."+key);
                    }
                    double npcScale=c.getDouble(root+".npc.scale",scale);
                    require(Double.isFinite(npcScale)&&npcScale>0&&npcScale<=10,root+".npc.scale");
                    String anchor=c.getString(root+".npc.position.anchor","stage").toLowerCase(Locale.ROOT);
                    require(Arrays.asList("stage","player","front","side").contains(anchor),root+".npc.position.anchor");
                    String facing=c.getString(root+".npc.position.facing","player").toLowerCase(Locale.ROOT);
                    require(Arrays.asList("player","stage","fixed").contains(facing),root+".npc.position.facing");
                    for(String coordinate:Arrays.asList("x","y","z","forward","side","yaw","pitch")){
                        double value=c.getDouble(root+".npc.position."+coordinate,0);
                        require(Double.isFinite(value)&&Math.abs(value)<=128,root+".npc.position."+coordinate);
                    }
                    String pose=c.getString(root+".npc.pose","standing").toLowerCase(Locale.ROOT);
                    require(Arrays.asList("standing","sneaking","sitting","sleeping","swimming","fall_flying","spin_attack","long_jumping","dying").contains(pose),root+".npc.pose");
                }
                List<String> order=c.getStringList(root+".order");require(new HashSet<>(order).size()==order.size(),root+".order duplicates");
                if(group.equals("tutorials")){
                    double rewardMoney=c.getDouble(root+".reward.money",0);
                    require(Double.isFinite(rewardMoney)&&rewardMoney>=0,root+".reward.money");
                    for(String slot:keys(c,root+".reward.items")){
                        int number;
                        try{number=Integer.parseInt(slot);}catch(NumberFormatException ex){throw new IllegalArgumentException(root+".reward.items."+slot+" must be a slot from 1 to 18");}
                        require(number>=1&&number<=18,root+".reward.items."+slot+" must be a slot from 1 to 18");
                        require(c.getItemStack(root+".reward.items."+slot)!=null,root+".reward.items."+slot+" is not a valid item");
                    }
                    String linkedGuide=c.getString(root+".guide");
                    require(linkedGuide==null||c.isConfigurationSection("guides."+linkedGuide),root+".guide refers to an unknown guide");
                }
                for(String stage:order){
                    String k=root+".stages."+id(stage);require(c.isConfigurationSection(k),k+" missing");
                    if(c.contains(k+".loc"))checkLoc(c,k+".loc");
                    for(String point:c.getStringList(k+".points"))try{loc(point);}catch(Exception e){throw new IllegalArgumentException(k+".points: "+e.getMessage());}
                    for(String list:Arrays.asList("frames","texts")){
                        int count=keys(c,k+"."+list).size();
                        for(int i=1;i<=count;i++){
                            String path=k+"."+list+"."+i;
                            try{require(ticks(c.getString(path+".seconds",""))>0,"Duration must be positive");}
                            catch(Exception e){throw new IllegalArgumentException(path+".seconds: "+e.getMessage());}
                            if(list.equals("frames")){checkLoc(c,path+".loc");require(TYPES.contains(c.getString(path+".type","linear")),path+".type");}
                            else require(c.isString(path+".message"),path+".message");
                        }
                    }
                    require(TYPES.contains(c.getString(k+".type","linear")),k+".type");
                }
                for(String key:Arrays.asList("scale","speed","start-distance","wait-distance","resume-distance"))
                    require(c.getDouble(root+"."+key,1)>0&&Double.isFinite(c.getDouble(root+"."+key,1)),root+"."+key);
            }
        }
    }
    void checkLoc(ConfigurationSection c,String k){try{loc(c.getString(k));}catch(Exception ex){throw new IllegalArgumentException(k+": "+ex.getMessage());}}
    void wand(PlayerInteractEvent e){
        Player user=e.getPlayer();ItemStack item=e.getItem();
        if(!user.hasPermission("helpgen.admin")||item==null||item.getType()!=Material.BLAZE_ROD||!item.hasItemMeta()||!item.getItemMeta().hasLore())return;
        List<String> lore=item.getItemMeta().getLore();if(lore.size()!=3||!lore.get(2).startsWith("HelpGen "))return;
        String[] a=lore.get(2).split(" ");if(a.length!=3)return;e.setCancelled(true);
        try{
            if(e.getAction().name().startsWith("RIGHT")){p.sessions.start(user,false,a[1],a[2],1,true);return;}
            if(e.getAction()!=Action.LEFT_CLICK_BLOCK)return;
            String k="guides."+id(a[1])+".stages."+id(a[2]);require(p.getConfig().contains(k),"Unknown stage");
            List<String> points=p.getConfig().getStringList(k+".points");
            if(user.isSneaking()){require(!points.isEmpty(),"No waypoints");points.remove(points.size()-1);}
            else points.add(pack(e.getClickedBlock().getLocation().add(.5,1,.5)));
            YamlConfiguration entry=new YamlConfiguration();entry.set("value",points);
            String before=p.getConfig().saveToString();p.getConfig().set(k+".points",points);
            try{HelpGen.atomic((YamlConfiguration)p.getConfig(),new File(p.getDataFolder(),"config.yml"));}catch(Exception ex){p.reloadConfig();throw ex;}
            previous=before;owner=user.getName();after=p.getConfig().saveToString();user.sendMessage("Waypoints: "+points.size());
        }catch(Exception ex){user.sendMessage(ex.getMessage());}
    }
    List<String> complete(CommandSender s,String command,String[] a){
        Collection<String> choices=Collections.emptyList();
        if(!command.equalsIgnoreCase("helpgen")){choices=new ArrayList<>(keys(p.getConfig(),command.equals("help")?"guides":"tutorials"));choices.add("leave");}
        else if(!s.hasPermission("helpgen.admin"))return Collections.emptyList();
        else if(a.length==1)choices=Arrays.asList("scene","helper","config","undo");
        else if(a.length==2)choices=a[0].equals("config")?Arrays.asList("browse","get","set","reload"):Arrays.asList("create","delete","add","remove","edit","editor","preview","info",a[0].equals("helper")?"npc":"reward");
        else if(a[0].equals("config")&&a.length==3&&a[1].equals("browse"))choices=p.getConfig().getKeys(true);
        else if(a[0].equals("config"))choices=p.getConfig().getKeys(true);
        else if(a[0].equals("helper")&&a.length==4&&a[1].equals("npc"))choices=Arrays.asList("type","scale","mode","view","name","pose","option","position");
        else if(a[0].equals("helper")&&a.length==5&&a[1].equals("npc")&&a[3].equals("mode"))choices=Arrays.asList("view","spect","npc","trail");
        else if(a[0].equals("helper")&&a.length==5&&a[1].equals("npc")&&a[3].equals("type")){
            List<String> types=new ArrayList<String>();
            for(EntityType type:EntityType.values())if(type.isAlive()&&type.isSpawnable())types.add(type.name());
            types.add("list");choices=types;
        }
        else if(a[0].equals("helper")&&a.length==5&&a[1].equals("npc")&&a[3].equals("view"))choices=Arrays.asList("forward","side","up");
        else if(a[0].equals("helper")&&a.length==5&&a[1].equals("npc")&&a[3].equals("pose"))choices=Arrays.asList("standing","sneaking","sitting","sleeping","swimming","fall_flying","spin_attack","long_jumping","dying");
        else if(a[0].equals("helper")&&a.length==5&&a[1].equals("npc")&&a[3].equals("position"))choices=Arrays.asList("anchor","facing","x","y","z","forward","side","yaw","pitch");
        else if(a[0].equals("helper")&&a.length==5&&a[1].equals("npc")&&a[3].equals("option"))choices=Arrays.asList("name-visible","ai","gravity","invulnerable","silent","collidable","glowing","baby","profession");
        else if(a[0].equals("helper")&&a.length==6&&a[1].equals("npc")&&a[3].equals("position")&&a[4].equals("anchor"))choices=Arrays.asList("stage","player","front","side");
        else if(a[0].equals("helper")&&a.length==6&&a[1].equals("npc")&&a[3].equals("position")&&a[4].equals("facing"))choices=Arrays.asList("player","stage","fixed");
        else if(a[0].equals("helper")&&a.length==6&&a[1].equals("npc")&&a[3].equals("option")&&Arrays.asList("name-visible","ai","gravity","invulnerable","silent","collidable","glowing","baby").contains(a[4]))choices=Arrays.asList("true","false");
        else{
            String group=a[0].equals("helper")?"guides":"tutorials";
            if(a.length==3)choices=keys(p.getConfig(),group);
            else if(a.length==4)choices=p.getConfig().getStringList(group+"."+a[2]+".order");
            else if(a.length==5)choices=group.equals("guides")?Arrays.asList("loc","wand","order"):Arrays.asList("loc","frame","locframe","text","order");
            else if(a[4].equals("frame"))choices=TYPES;
        }
        List<String> result=new ArrayList<>();for(String opt:choices)if(opt.startsWith(a[a.length-1]))result.add(opt);return result;
    }
}
