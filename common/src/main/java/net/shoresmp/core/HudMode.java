package net.shoresmp.core;

import java.util.Locale;

/** Resolves the mode from Shore's host, sidebar title or backend command namespace, never from chat. */
public enum HudMode {
    DEFAULT("Default"), MULTIKITS("MultiKits"), SHOP("Shop Survival");
    public final String label;

    HudMode(String label){this.label=label;}

    public static boolean isShoreHost(String address){
        String host=host(address);
        return host.equals("shoresmp.net")||host.endsWith(".shoresmp.net");
    }

    private static String host(String address){
        if(address==null||address.length()>255)return "";
        String value=address.strip().toLowerCase(Locale.ROOT);
        int colon=value.indexOf(':');
        if(colon>=0){
            if(!value.substring(colon+1).matches("[0-9]{1,5}"))return "";
            value=value.substring(0,colon);
        }
        return value.endsWith(".")?value.substring(0,value.length()-1):value;
    }

    public static HudMode fromConnection(String address, String sidebarTitle, HudMode commandMode){
        if(!isShoreHost(address))return DEFAULT;
        if(sidebarTitle!=null && sidebarTitle.length()<=128){
            String title=sidebarTitle.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");
            if(title.equals("multikits")||title.equals("shoresmpmultikits")||title.equals("multikitsshoresmp"))return MULTIKITS;
            if(title.equals("shopsurvival")||title.equals("shoresmpshopsurvival")||title.equals("shopsurvivalshoresmp"))return SHOP;
        }
        if(commandMode!=null&&commandMode!=DEFAULT)return commandMode;
        String host=host(address);
        return switch(host){
            case "multikits.shoresmp.net" -> MULTIKITS;
            case "shop.shoresmp.net","shopsurvival.shoresmp.net","shop-survival.shoresmp.net" -> SHOP;
            default -> DEFAULT;
        };
    }

    public static HudMode fromCommands(Iterable<String> commandRoots){
        for(String name:commandRoots)if(name.startsWith("multikitscore:"))return MULTIKITS;
        return DEFAULT;
    }

    public static HudMode active(boolean enabled, HudMode detected, HudMode override){
        return !enabled?DEFAULT:override==null?detected:override;
    }
}
