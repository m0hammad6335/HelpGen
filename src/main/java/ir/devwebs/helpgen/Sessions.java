package ir.devwebs.helpgen;

import java.util.*;
import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.event.*;
import org.bukkit.event.player.*;

final class Sessions implements Listener {
    final HelpGen plugin;
    final Map<UUID,Run> active=new HashMap<>();
    Sessions(HelpGen p){plugin=p;}
    static class Run {
        boolean tour,preview,driving,waiting,blocked;
        int stage,frame=1,text=1,elapsed,point,obstacle;
        List<String> order;
        ConfigurationSection cfg;
        String id;
        Scoreboard board;
        Object bar;
        LivingEntity npc;
        ArmorStand cameraAnchor;
        Location viewOrigin;
        Location viewAnchorLocation;
        int viewTicks;
        Location marker;
        GameMode previousMode;
        String guideMode;
        int ticks;
    }
    String path(Run r){return "stages."+r.order.get(r.stage);}
    void start(Player p,boolean tour,String id,String stage,int frame,boolean preview){
        ConfigurationSection c=plugin.getConfig().getConfigurationSection((tour?"tutorials.":"guides.")+Data.id(id));
        Data.require(c!=null,"Unknown ID: "+id);
        Run r=new Run();r.tour=tour;r.cfg=c;r.order=c.getStringList("order");r.id=id;r.preview=preview;
        Data.require(!r.order.isEmpty(),"No stages: "+id);
        for(String s:r.order){
            String key="stages."+s;Location dest=Data.loc(c.getString(key+".loc"));
            for(String n:Data.keys(c,key+".frames")){
                Location l=Data.loc(c.getString(key+".frames."+n+".loc"));
                Data.require(l.getWorld()==dest.getWorld(),"Frame world differs: "+s);
            }
        }
        r.stage=stage==null?0:r.order.indexOf(stage);Data.require(r.stage>=0,"Unknown stage");
        Data.require(frame>=1 && frame<=Math.max(1,Data.keys(c,path(r)+".frames").size()),"Unknown frame");
        r.frame=frame;stop(p,false);
        String savedKey=p.getUniqueId()+".guide-restore";
        String configuredMode=tour?"":c.getString("mode","npc").toLowerCase(Locale.ROOT);
        if(!tour&&(configuredMode.equals("spect")||configuredMode.equals("view"))){
            // Persist the pre-guide state so a disconnect or plugin reload cannot strand a player in Spectator.
            savePlayerState(p,savedKey);
            plugin.persist();
        }
        if(tour){
            String k=p.getUniqueId()+".restore";
            savePlayerState(p,k);plugin.persist();
            r.board=p.getScoreboard();
        }
        active.put(p.getUniqueId(),r);
        try{
            if(tour){p.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard());p.setGameMode(GameMode.SPECTATOR);}
            enter(p,r);
        }catch(RuntimeException ex){stop(p,false);throw ex;}
    }
    void enter(Player p,Run r){
        String k=path(r);
        Location loc=Data.loc(r.cfg.getString(k+".loc"));
        r.elapsed=0;r.text=1;r.point=0;r.obstacle=0;r.blocked=false;r.waiting=false;
        if(r.tour){drive(p,r,Data.loc(r.cfg.getString(k+".frames."+r.frame+".loc",Data.pack(loc))));}
        else{
            r.guideMode=r.cfg.getString("mode","npc").toLowerCase(Locale.ROOT);
            Data.require(Arrays.asList("view","spect","npc","trail").contains(r.guideMode),"Unknown guide mode. Choose view, spect, npc or trail.");
            r.marker=loc;r.waiting=true;r.elapsed=-1;
            p.sendMessage("Guide: "+r.order.get(r.stage)+" @ "+Data.pack(loc));
            if(r.guideMode.equals("spect")){
                if(r.previousMode==null)r.previousMode=p.getGameMode();
                if(r.previousMode!=GameMode.SPECTATOR)p.setGameMode(GameMode.SPECTATOR);
            }
            if(r.guideMode.equals("view")){
                ConfigurationSection view=r.cfg.getConfigurationSection("view");
                if(view==null)view=r.cfg;
                String anchor=view.getString("anchor","stage").toLowerCase(Locale.ROOT);
                if(anchor.equals("stage"))r.viewOrigin=loc.clone();
                else if(anchor.equals("npc"))r.viewOrigin=NpcStyler.position(loc,p,r.cfg);
                else if(anchor.equals("player")&&r.viewOrigin==null)r.viewOrigin=p.getLocation().clone();
                r.viewAnchorLocation=ViewMode.update(p,r.viewOrigin,view,r.viewAnchorLocation,r.viewTicks/20.0);
                if(r.cameraAnchor==null||!r.cameraAnchor.isValid())r.cameraAnchor=ViewMode.createAnchor(p,r.viewAnchorLocation);
                else ViewMode.moveAnchor(p,r.cameraAnchor,r.viewAnchorLocation);
            }
            Location npcLocation=NpcStyler.position(loc,p,r.cfg);
            if(r.npc!=null)r.npc.teleport(npcLocation);else if(!r.guideMode.equals("view"))spawn(p,r);
            if(r.guideMode.equals("spect")&&r.npc!=null){
                try{setSpectatorTarget(p,r.npc);}catch(ReflectiveOperationException ignored){}
            }
        }
    }
    void spawn(Player p,Run r){
        // Default visibility must be disabled before the entity enters the world.
        Location spawnLocation=NpcStyler.position(r.marker,p,r.cfg);
        try{
            Class<?> kind;
            try{kind=EntityType.valueOf(r.cfg.getString("npc.type",r.cfg.getString("type","WARDEN")).toUpperCase(Locale.ROOT)).getEntityClass();}
            catch(IllegalArgumentException e){kind=Villager.class;}
            if(kind==null||!LivingEntity.class.isAssignableFrom(kind))return;
            java.util.function.Consumer<LivingEntity> init=e->{
                try{
                    try{Entity.class.getMethod("setVisibleByDefault",boolean.class).invoke(e,false);}
                    catch(ReflectiveOperationException unavailable){/* Older compatible forks may lack private visibility. */}
                    NpcStyler.apply(e,r.cfg);
                }catch(Exception ex){throw new IllegalStateException(ex);}
            };
            try{
                java.lang.reflect.Method show=Player.class.getMethod("showEntity",org.bukkit.plugin.Plugin.class,Entity.class);
                r.npc=spawnPrivately(spawnLocation,kind,init);
                show.invoke(p,plugin,r.npc);
            }catch(NoSuchMethodException legacyServer){
                // Spigot 1.8 has no per-player entity visibility API or Consumer spawn overload.
                // Keep the guide usable there with the older spawnEntity API.
                EntityType type;
                try{type=EntityType.valueOf(r.cfg.getString("npc.type",r.cfg.getString("type","VILLAGER")).toUpperCase(Locale.ROOT));}
                catch(IllegalArgumentException ex){type=EntityType.VILLAGER;}
                Entity spawned=spawnLocation.getWorld().spawnEntity(spawnLocation,type);
                if(spawned instanceof LivingEntity){
                    r.npc=(LivingEntity)spawned;
                    NpcStyler.apply(r.npc,r.cfg);
                    p.sendMessage(ChatColor.YELLOW+"This server displays guide NPCs to everyone.");
                }else spawned.remove();
            }
        }catch(ReflectiveOperationException ex){if(r.npc!=null){r.npc.remove();r.npc=null;}}
    }
    private LivingEntity spawnPrivately(Location location,Class<?> kind,java.util.function.Consumer<LivingEntity> initializer)
            throws ReflectiveOperationException {
        try{
            java.lang.reflect.Method spawn=World.class.getMethod("spawn",Location.class,Class.class,java.util.function.Consumer.class);
            return (LivingEntity)spawn.invoke(location.getWorld(),location,kind,initializer);
        }catch(NoSuchMethodException paperApi){
            Class<?> reasonType=Class.forName("org.bukkit.event.entity.CreatureSpawnEvent$SpawnReason");
            @SuppressWarnings({"rawtypes","unchecked"})
            Object custom=Enum.valueOf((Class<? extends Enum>)reasonType.asSubclass(Enum.class),"CUSTOM");
            java.lang.reflect.Method spawn=World.class.getMethod("spawn",Location.class,Class.class,reasonType,boolean.class,java.util.function.Consumer.class);
            return (LivingEntity)spawn.invoke(location.getWorld(),location,kind,custom,true,initializer);
        }
    }
    void drive(Player p,Run r,Location l){
        r.driving=true;
        try{Data.require(p.teleport(l),"Camera teleport failed");}finally{r.driving=false;}
    }
    void tick(Player p,Run r){
        if(!r.tour){guide(p,r);return;}
        String k=path(r), frames=k+".frames."; int count=Data.keys(r.cfg,k+".frames").size();
        if(r.frame<=count){
            String f=frames+r.frame;
            Location a=Data.loc(r.cfg.getString(f+".loc")),b=Data.loc(r.cfg.getString(frames+(r.frame+1)+".loc",r.cfg.getString(k+".loc")));
            Location prev=Data.loc(r.cfg.getString(frames+(r.frame-1)+".loc",Data.pack(a)));
            Location next=r.frame+1<count?Data.loc(r.cfg.getString(frames+(r.frame+2)+".loc")):Data.loc(r.cfg.getString(k+".loc"));
            int duration=Data.ticks(r.cfg.getString(f+".seconds"));
            drive(p,r,Data.motion(prev,a,b,next,(double)++r.elapsed/duration,r.cfg.getString(f+".type",r.cfg.getString(k+".type","linear")),r.cfg.getConfigurationSection(k)));
            if(r.elapsed<duration)return;
            r.frame++;r.elapsed=0;if(r.frame<=count)return;
        }
        String msg=k+".texts."+r.text;
        if(r.cfg.contains(msg)){
            if(r.elapsed==0)show(p,r,r.cfg.getString(msg+".message",""));
            if(++r.elapsed<=Data.ticks(r.cfg.getString(msg+".seconds")))return;
            r.text++;r.elapsed=0;
            if(r.cfg.contains(k+".texts."+r.text))return;
        }
        advance(p,r);
    }
    void show(Player p,Run r,String msg){
        hide(r);
        try{
            Class<?> color=Class.forName("org.bukkit.boss.BarColor"),style=Class.forName("org.bukkit.boss.BarStyle"),flag=Class.forName("org.bukkit.boss.BarFlag");
            Object flags=java.lang.reflect.Array.newInstance(flag,0);
            r.bar=Bukkit.class.getMethod("createBossBar",String.class,color,style,flags.getClass()).invoke(null,Data.color(msg),color.getField("BLUE").get(null),style.getField("SOLID").get(null),flags);
            Class.forName("org.bukkit.boss.BossBar").getMethod("addPlayer",Player.class).invoke(r.bar,p);
        }catch(ReflectiveOperationException e){p.sendMessage(Data.color(msg));}
    }
    void hide(Run r){if(r.bar!=null)try{Class.forName("org.bukkit.boss.BossBar").getMethod("removeAll").invoke(r.bar);}catch(Exception ignored){}r.bar=null;}
    void advance(Player p,Run r){
        hide(r);
        if(++r.stage>=r.order.size()){stop(p,true);return;}
        r.frame=1;enter(p,r);
    }
    void guide(Player p,Run r){
        if("view".equals(r.guideMode)){
            ConfigurationSection view=r.cfg.getConfigurationSection("view");
            if(view==null)view=r.cfg;
            r.viewTicks++;
            r.viewAnchorLocation=ViewMode.update(p,r.viewOrigin,view,r.viewAnchorLocation,r.viewTicks/20.0);
            if(r.cameraAnchor==null||!r.cameraAnchor.isValid()){
                r.cameraAnchor=ViewMode.createAnchor(p,r.viewAnchorLocation);
            }else{
                ViewMode.moveAnchor(p,r.cameraAnchor,r.viewAnchorLocation);
            }
            if(r.viewTicks%5==0)ViewMode.render(p,r.viewAnchorLocation);
        }
        if("trail".equals(r.guideMode)&&++r.ticks%5==0&&p.getWorld()==r.marker.getWorld())
            p.playEffect(r.marker,Effect.MOBSPAWNER_FLAMES,0);
        if(r.blocked || p.getWorld()!=r.marker.getWorld())return;
        double distance=p.getLocation().distance(r.marker);
        if(r.waiting){
            if(r.elapsed<0){
                if(!"view".equals(r.guideMode)&&distance>r.cfg.getDouble("start-distance",5))return;
                p.sendMessage(Data.color(r.cfg.getString(path(r)+".message",r.order.get(r.stage))));
                r.elapsed=0;
                if(r.stage==r.order.size()-1){stop(p,true);return;}
                if(!r.cfg.contains(path(r)+".wait"))HelpGen.button(p,"Continue","/helpgen:help next");
            }
            if(r.cfg.contains(path(r)+".wait") && ++r.elapsed>=Data.ticks(r.cfg.getString(path(r)+".wait")))r.waiting=false;
            return;
        }
        if(distance>r.cfg.getDouble("wait-distance",10))r.ticks=-100000;
        if(r.ticks<0 && distance>r.cfg.getDouble("resume-distance",5))return;
        r.ticks=Math.max(0,r.ticks);
        List<String> points=r.cfg.getStringList(path(r)+".points");
        Location target=Data.loc(r.point<points.size()?points.get(r.point):r.cfg.getString("stages."+r.order.get(r.stage+1)+".loc"));
        if(target.getWorld()!=r.marker.getWorld()){blocked(p,r);return;}
        org.bukkit.util.Vector delta=target.toVector().subtract(r.marker.toVector());
        double d=delta.length(),step=r.cfg.getDouble("speed",.16);
        Location pos=d<=step?target:r.marker.clone().add(delta.multiply(step/d));
        if(pos.getBlock().getType().isSolid()||pos.clone().add(0,1,0).getBlock().getType().isSolid()){
            if(++r.obstacle>=Data.ticks(r.cfg.getString("blocked-time","3s")))blocked(p,r);
            return;
        }
        r.obstacle=0;r.marker=pos;if(r.npc!=null){r.npc.teleport(NpcStyler.position(pos,p,r.cfg));if(r.guideMode.equals("spect"))try{setSpectatorTarget(p,r.npc);}catch(ReflectiveOperationException ignored){}}
        if(d<=step && ++r.point>points.size())advance(p,r);
    }
    void blocked(Player p,Run r){r.blocked=true;HelpGen.button(p,"Retry","/helpgen:help retry");HelpGen.button(p,"Skip","/helpgen:help skip");}
    void action(Player p,String a){
        Run r=active.get(p.getUniqueId());Data.require(r!=null&&!r.tour,"No guide running");
        if(a.equals("next")){Data.require(r.waiting&&r.elapsed>=0,"Reach the guide first");r.waiting=false;}
        else{Data.require(r.blocked,"Path is clear");r.blocked=false;r.obstacle=0;if(a.equals("skip"))advance(p,r);}
    }
    void restore(Player p){
        String k=p.getUniqueId()+".restore";if(!plugin.state.contains(k))return;
        restoreState(p,k);
    }
    private void restoreGuide(Player p){
        String k=p.getUniqueId()+".guide-restore";if(!plugin.state.contains(k))return;
        restoreState(p,k);
    }
    private void restoreState(Player p,String key){
        String mode=plugin.state.getString(key+".mode");
        String packed=plugin.state.getString(key+".loc");
        try{
            if(mode!=null)p.setGameMode(GameMode.valueOf(mode));
            if(packed==null||p.teleport(Data.loc(packed))){
                if(restoreSpectatorTarget(p,key)){
                    plugin.state.set(key,null);plugin.persist();
                }
            }
        }catch(RuntimeException ex){
            plugin.getLogger().warning("Could not restore player state for "+p.getUniqueId()+": "+ex.getMessage());
        }
    }
    private void savePlayerState(Player player,String key){
        plugin.state.set(key+".loc",Data.pack(player.getLocation()));
        plugin.state.set(key+".mode",player.getGameMode().name());
        plugin.state.set(key+".spectator-target",null);
        if(player.getGameMode()==GameMode.SPECTATOR){
            try{
                Object target=Player.class.getMethod("getSpectatorTarget").invoke(player);
                if(target instanceof Entity)plugin.state.set(key+".spectator-target",((Entity)target).getUniqueId().toString());
            }catch(ReflectiveOperationException ignored){}
        }
    }
    private boolean restoreSpectatorTarget(Player player,String key){
        String targetId=plugin.state.getString(key+".spectator-target");
        if(targetId==null||player.getGameMode()!=GameMode.SPECTATOR)return true;
        UUID id;
        try{id=UUID.fromString(targetId);}catch(IllegalArgumentException ex){return true;}
        for(World world:Bukkit.getWorlds())for(Entity entity:world.getEntities()){
            if(!entity.getUniqueId().equals(id))continue;
            try{setSpectatorTarget(player,entity);}
            catch(ReflectiveOperationException ignored){}
            return true;
        }
        // A missing entity may have despawned or belong to an unloaded chunk.
        // The player state is restored as far as the server permits, so do not
        // retain an unresolvable recovery record indefinitely.
        return true;
    }
    private void setSpectatorTarget(Player player,Entity target) throws ReflectiveOperationException {
        Player.class.getMethod("setSpectatorTarget",Entity.class).invoke(player,target);
    }
    void stop(Player p,boolean completed){
        Run r=active.remove(p.getUniqueId());if(r==null)return;
        hide(r);if(r.npc!=null)r.npc.remove();
        if(!r.tour&&"view".equals(r.guideMode)){
            ViewMode.removeAnchor(p,r.cameraAnchor);
            restoreGuide(p);
        }else if(!r.tour&&"spect".equals(r.guideMode)){
            try{setSpectatorTarget(p,null);}catch(ReflectiveOperationException ignored){}
            restoreGuide(p);
        }
        if(r.tour){if(r.board!=null)p.setScoreboard(r.board);restore(p);}
        if(r.preview){plugin.menu(p);return;}
        if(completed){
            p.sendMessage(Data.color(r.cfg.getString("finished","Completed!")));
            if(r.tour){plugin.reward(p,r.id,r.cfg);String guide=r.cfg.getString("guide");
                if(guide!=null)HelpGen.button(p,"Start guide: "+guide,"/helpgen:help "+Data.id(guide));}
        }
    }
    @EventHandler public void move(PlayerMoveEvent e){
        Run r=active.get(e.getPlayer().getUniqueId());
        if(r==null||r.driving)return;
        if(r.tour){e.setTo(e.getFrom());return;}
        if("view".equals(r.guideMode)&&!r.cfg.getBoolean("view.allow-look",true)){
            Location from=e.getFrom(),to=e.getTo(),anchor=r.viewAnchorLocation;
            if(anchor!=null)e.setTo(new Location(from.getWorld(),from.getX(),from.getY(),from.getZ(),anchor.getYaw(),anchor.getPitch()));
            else e.setTo(from);
            return;
        }
        if("spect".equals(r.guideMode)&&r.cfg.getBoolean("spect.lock-position",true)){
            Location from=e.getFrom(),to=e.getTo();
            boolean allowLook=r.cfg.getBoolean("spect.allow-look",true);
            e.setTo(allowLook
                    ?new Location(from.getWorld(),from.getX(),from.getY(),from.getZ(),to.getYaw(),to.getPitch())
                    :from);
        }
    }
    @EventHandler public void teleport(PlayerTeleportEvent e){Run r=active.get(e.getPlayer().getUniqueId());if(r!=null&&!r.driving&&(r.tour||("spect".equals(r.guideMode)&&r.cfg.getBoolean("spect.lock-position",true))))e.setCancelled(true);}
    @EventHandler public void interact(PlayerInteractEntityEvent e){Run r=active.get(e.getPlayer().getUniqueId());if(r!=null&&r.tour)e.setCancelled(true);}
    @EventHandler public void quit(PlayerQuitEvent e){Run r=active.get(e.getPlayer().getUniqueId());if(r!=null)r.preview=false;stop(e.getPlayer(),false);}
    @EventHandler public void join(PlayerJoinEvent e){restore(e.getPlayer());restoreGuide(e.getPlayer());}
}
