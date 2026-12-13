package ir.devwebs.helpgen;

import java.util.*;
import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;

final class Data {
    static void require(boolean ok, String message) {
        if (!ok) throw new IllegalArgumentException(message);
    }
    static String id(String s) {
        require(s.matches("[a-zA-Z0-9_-]{1,48}"), "Use letters, numbers, _ or - for IDs.");
        return s;
    }
    static String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }
    static int ticks(String s) {
        require(s.matches("[0-9]+(\\.[0-9]+)?s"), "Expected seconds, e.g. 0.5s");
        double n = Double.parseDouble(s.substring(0,s.length()-1))*20;
        require(n <= Integer.MAX_VALUE, "Duration too large");
        return n == 0 ? 0 : (int)Math.max(1,Math.round(n));
    }
    static String pack(Location l) {
        return String.format(Locale.ROOT,"%s %s %s %s %s %s",l.getWorld().getName(),l.getX(),l.getY(),l.getZ(),l.getYaw(),l.getPitch());
    }
    static Location loc(String s) {
        require(s != null,"Location is missing");
        String[] a=s.trim().split("\\s+"); int k=a.length-5;
        require(k>=1,"Expected world x y z yaw pitch");
        World w=Bukkit.getWorld(String.join(" ",Arrays.copyOf(a,k)));
        require(w!=null,"World unavailable: "+s);
        double[] v=new double[5];
        for(int i=0;i<5;i++){v[i]=Double.parseDouble(a[k+i]);require(Double.isFinite(v[i]),"Invalid coordinate");}
        return new Location(w,v[0],v[1],v[2],(float)v[3],(float)v[4]);
    }
    static Set<String> keys(ConfigurationSection c,String p) {
        ConfigurationSection section=c.getConfigurationSection(p);
        return section==null?Collections.<String>emptySet():section.getKeys(false);
    }
    static final List<String> TYPES=Arrays.asList("linear hold ease_in ease_out ease_in_out smootherstep arc_up arc_down arc_left arc_right rise_glide glide_drop orbit_left orbit_right spiral_in helix s_curve wave spline step".split(" "));
    static Location motion(Location prev, Location a,Location b, Location next,double t,String type,ConfigurationSection cfg) {
        if(t>=1)return b.clone();
        double u=t, h=0, side=0, sine=Math.sin(Math.PI*t);
        double height=cfg.getDouble("height",2), radius=cfg.getDouble("radius",2);
        double angle=2*Math.PI*t*cfg.getDouble("waves",1);
        switch(type){
        case "hold":u=0;break;
        case "ease_in":u=t*t;break;
        case "ease_out":u=t*(2-t);break;
        case "ease_in_out":u=t*t*(3-2*t);break;
        case "smootherstep":u=t*t*t*(10+t*(-15+6*t));break;
        case "arc_up":h=height*sine;break;
        case "arc_down":h=-height*sine;break;
        case "arc_left":side=-radius*sine;break;
        case "arc_right":side=radius*sine;break;
        case "rise_glide":h=height*sine*(2-2*t);break;
        case "glide_drop":h=height*sine*2*t;break;
        case "wave":h=height*Math.sin(angle)*sine;break;
        case "s_curve":side=radius*Math.sin(2*Math.PI*t);break;
        case "helix":h=height*sine*Math.cos(angle);side=radius*sine*Math.sin(angle);break;
        case "spiral_in":h=height*sine*(1-t)*Math.cos(angle);side=radius*sine*(1-t)*Math.sin(angle);break;
        case "step":u=Math.floor(t*5)/5+Math.min(1,(t*5%1)*2)/5;break;
        default:break;
        }
        double dx=b.getX()-a.getX(),dz=b.getZ()-a.getZ(),length=Math.hypot(dx,dz);
        Location l=a.clone().add(dx*u,(b.getY()-a.getY())*u+h,dz*u);
        if(type.startsWith("orbit_")){
            double r=(type.endsWith("left")?-1:1)*Math.PI*t;
            l.setX(b.getX()-(1-t)*(dx*Math.cos(r)-dz*Math.sin(r)));
            l.setZ(b.getZ()-(1-t)*(dx*Math.sin(r)+dz*Math.cos(r)));
        } else if(type.equals("spline")){
            org.bukkit.util.Vector v=a.toVector().multiply(2).add(b.toVector().subtract(prev.toVector()).multiply(t))
                .add(prev.toVector().multiply(2).subtract(a.toVector().multiply(5)).add(b.toVector().multiply(4)).subtract(next.toVector()).multiply(t*t))
                .add(prev.toVector().multiply(-1).add(a.toVector().multiply(3)).subtract(b.toVector().multiply(3)).add(next.toVector()).multiply(t*t*t)).multiply(.5);
            l.setX(v.getX());l.setY(v.getY());l.setZ(v.getZ());
        } else if(length>0)l.add(-dz/length*side,0,dx/length*side);
        double yaw=((b.getYaw()-a.getYaw())%360+540)%360-180;
        l.setYaw((float)(a.getYaw()+yaw*u));l.setPitch((float)(a.getPitch()+(b.getPitch()-a.getPitch())*u));
        return l;
    }
}
