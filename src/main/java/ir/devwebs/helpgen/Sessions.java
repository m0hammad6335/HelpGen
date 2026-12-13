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
        if(tour){
            String k=p.getUniqueId()+".restore";
            plugin.state.set(k+".loc",Data.pack(p.getLocation()));plugin.state.set(k+".mode",p.getGameMode().name());plugin.persist();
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
            if(r.npc!=null)r.npc.teleport(loc);else if(!r.guideMode.equals("view"))spawn(p,r);
            if(r.guideMode.equals("spect")&&r.npc!=null)p.setSpectatorTarget(r.npc);
        }
    }
    void spawn(Player p,Run r){
        // Default visibility must be disabled before the entity enters the world.
        try{
            Class<?> kind;
            try{kind=EntityType.valueOf(r.cfg.getString("type","WARDEN").toUpperCase(Locale.ROOT)).getEntityClass();}
            catch(IllegalArgumentException e){kind=Villager.class;}
            if(kind==null||!LivingEntity.class.isAssignableFrom(kind))return;
            java.util.function.Consumer<LivingEntity> init=e->{
                try{
                    Entity.class.getMethod("setVisibleByDefault",boolean.class).invoke(e,false);
                    LivingEntity.class.getMethod("setAI",boolean.class).invoke(e,false);
                    Entity.class.getMethod("setInvulnerable",boolean.class).invoke(e,true);
                    Entity.class.getMethod("setGravity",boolean.class).invoke(e,false);
                    Entity.class.getMethod("setPersistent",boolean.class).invoke(e,false);
                    e.setCustomName(r.cfg.getString("name","Guide"));e.setCustomNameVisible(true);
                    try{
                        Class<?> at=Class.forName("org.bukkit.attribute.Attribute");
                        Object scale;
                        try{scale=at.getField("SCALE").get(null);}catch(NoSuchFieldException ex){scale=at.getField("GENERIC_SCALE").get(null);}
                        Object value=LivingEntity.class.getMethod("getAttribute",at).invoke(e,scale);
                        if(value!=null)Class.forName("org.bukkit.attribute.AttributeInstance").getMethod("setBaseValue",double.class).invoke(value,r.cfg.getDouble("scale",.7));
                    }catch(ReflectiveOperationException ignored){}
                }catch(Exception ex){throw new IllegalStateException(ex);}
            };
            try{
                java.lang.reflect.Method show=Player.class.getMethod("showEntity",org.bukkit.plugin.Plugin.class,Entity.class);
                r.npc=(LivingEntity)World.class.getMethod("spawn",Location.class,Class.class,java.util.function.Consumer.class)
                    .invoke(r.marker.getWorld(),r.marker,kind,init);
                show.invoke(p,plugin,r.npc);
            }catch(NoSuchMethodException legacyServer){
                // Spigot 1.8 has no per-player entity visibility API or Consumer spawn overload.
                // Keep the guide usable there with the older spawnEntity API.
                EntityType type;
                try{type=EntityType.valueOf(r.cfg.getString("type","VILLAGER").toUpperCase(Locale.ROOT));}
                catch(IllegalArgumentException ex){type=EntityType.VILLAGER;}
                Entity spawned=r.marker.getWorld().spawnEntity(r.marker,type);
                if(spawned instanceof LivingEntity){
                    r.npc=(LivingEntity)spawned;
                    r.npc.setCustomName(r.cfg.getString("name","Guide"));r.npc.setCustomNameVisible(true);
                    try{LivingEntity.class.getMethod("setAI",boolean.class).invoke(r.npc,false);}catch(ReflectiveOperationException ignored){}
                    try{Entity.class.getMethod("setInvulnerable",boolean.class).invoke(r.npc,true);}catch(ReflectiveOperationException ignored){}
                }else spawned.remove();
            }
        }catch(ReflectiveOperationException ex){if(r.npc!=null){r.npc.remove();r.npc=null;}}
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
            r.bar=Bukkit.class.getMethod("createBossBar",String.class,color,style,flags.getClass()).invoke(null,msg,color.getField("BLUE").get(null),style.getField("SOLID").get(null),flags);
            Class.forName("org.bukkit.boss.BossBar").getMethod("addPlayer",Player.class).invoke(r.bar,p);
        }catch(ReflectiveOperationException e){p.sendMessage(msg);}
    }
    void hide(Run r){if(r.bar!=null)try{Class.forName("org.bukkit.boss.BossBar").getMethod("removeAll").invoke(r.bar);}catch(Exception ignored){}r.bar=null;}
    void advance(Player p,Run r){
        hide(r);
        if(++r.stage>=r.order.size()){stop(p,true);return;}
        r.frame=1;enter(p,r);
    }
    void guide(Player p,Run r){
        if(r.npc==null && ++r.ticks%5==0 && p.getWorld()==r.marker.getWorld()){
            Location visual=r.marker.clone();
            if(r.guideMode.equals("view")){
                double forward=r.cfg.getDouble("view.forward",1.4),side=r.cfg.getDouble("view.side",0),up=r.cfg.getDouble("view.up",0.2);
                float yaw=p.getLocation().getYaw();double radians=Math.toRadians(yaw);
                visual.add(-Math.sin(radians)*forward-Math.cos(radians)*side,up,Math.cos(radians)*forward-Math.sin(radians)*side);
            }
            p.playEffect(visual,Effect.MOBSPAWNER_FLAMES,0);
        }
        if(r.blocked || p.getWorld()!=r.marker.getWorld())return;
        double distance=p.getLocation().distance(r.marker);
        if(r.waiting){
            if(r.elapsed<0){
                if(distance>r.cfg.getDouble("start-distance",5))return;
                p.sendMessage(r.cfg.getString(path(r)+".message",r.order.get(r.stage)));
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
        r.obstacle=0;r.marker=pos;if(r.npc!=null){r.npc.teleport(pos);if(r.guideMode.equals("spect"))p.setSpectatorTarget(r.npc);}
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
        Location l=Data.loc(plugin.state.getString(k+".loc"));
        p.setGameMode(GameMode.valueOf(plugin.state.getString(k+".mode")));
        if(p.teleport(l)){plugin.state.set(k,null);plugin.persist();}
    }
    void stop(Player p,boolean completed){
        Run r=active.remove(p.getUniqueId());if(r==null)return;
        hide(r);if(r.npc!=null)r.npc.remove();
        if(!r.tour&&r.previousMode!=null){
            p.setSpectatorTarget(null);
            if(p.getGameMode()!=r.previousMode)p.setGameMode(r.previousMode);
        }
        if(r.tour){if(r.board!=null)p.setScoreboard(r.board);restore(p);}
        if(r.preview){plugin.menu(p);return;}
        if(completed){
            p.sendMessage(r.cfg.getString("finished","Completed!"));
            if(r.tour){plugin.reward(p,r.id,r.cfg);String guide=r.cfg.getString("guide");
                if(guide!=null)HelpGen.button(p,"Start guide: "+guide,"/helpgen:help "+Data.id(guide));}
        }
    }
    @EventHandler public void move(PlayerMoveEvent e){Run r=active.get(e.getPlayer().getUniqueId());if(r!=null&&r.tour&&!r.driving)e.setTo(e.getFrom());}
    @EventHandler public void teleport(PlayerTeleportEvent e){Run r=active.get(e.getPlayer().getUniqueId());if(r!=null&&r.tour&&!r.driving)e.setCancelled(true);}
    @EventHandler public void interact(PlayerInteractEntityEvent e){Run r=active.get(e.getPlayer().getUniqueId());if(r!=null&&r.tour)e.setCancelled(true);}
    @EventHandler public void quit(PlayerQuitEvent e){Run r=active.get(e.getPlayer().getUniqueId());if(r!=null)r.preview=false;stop(e.getPlayer(),false);}
    @EventHandler public void join(PlayerJoinEvent e){restore(e.getPlayer());}
}
