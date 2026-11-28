package net.shoresmp.fabric;

import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.shoresmp.core.PowerLore;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;


/** HUD state only. Does not send packets or predict whether an ability will fire. */
public final class ShorePowerHud {
    private static final int MAX_TRACKED_GROUPS=128;
    private static final LinkedHashMap<Identifier,Integer> durations=new LinkedHashMap<>();
    private static Object player;
    private static ItemStack held;
    private static LoreComponent seenLore;
    private static PowerLore.Details details;
    private static String name="";
    private static int shownSeconds=Integer.MIN_VALUE;
    private static String status="";
    private static String action="";
    private ShorePowerHud() {}

    public static void clear() {
        durations.clear();player=null;held=null;seenLore=null;
        details=null;cachedDisplay=null;shownSeconds=Integer.MIN_VALUE;name="";status="";action="";
    }

    private static void updatePlayer(MinecraftClient client) {
        if (player!=client.player) { clear();player=client.player; }
    }

    static boolean isShore(MinecraftClient client) {
        if (client.isInSingleplayer()) return false;
        if (ShoreClient.hasCompanion()) return true;
        var server=client.getCurrentServerEntry();
        if(server==null) return false;
        String host=server.address.strip().toLowerCase(Locale.ROOT);
        int port=host.indexOf(':');
        if (port>=0) host=host.substring(0,port);
        if (host.endsWith(".")) host=host.substring(0,host.length()-1);
        return host.equals("shoresmp.net") || host.endsWith(".shoresmp.net");
    }

    public static void packet(MinecraftClient client,Identifier group,int ticks) {
        if(client.player==null || !isShore(client)) return;
        updatePlayer(client);
        if(ticks<=0) {durations.remove(group);return;}
        if(durations.size()>=MAX_TRACKED_GROUPS && !durations.containsKey(group)) durations.pollFirstEntry();
        durations.put(group,ticks);
    }

    private static Display cachedDisplay;
    record Display(String name,String action,String status,boolean cooling) {}

    static Display display(MinecraftClient client) {
        if(client.player==null || client.player.isSpectator() || !isShore(client)) return null;
        updatePlayer(client);
        ItemStack stack=client.player.getMainHandStack();
        LoreComponent lore=stack.get(DataComponentTypes.LORE);
        if (lore==null) {held=null;seenLore=null;details=null;return null;}
        if (held!=stack || seenLore!=lore) {
            held=stack;seenLore=lore;
            var lines=new ArrayList<String>(Math.min(48,lore.lines().size()));
            for(int i=0;i<Math.min(48,lore.lines().size());i++) lines.add(lore.lines().get(i).getString());
            details=PowerLore.find(lines);
            if(details!=null) {
                name=PowerLore.shorten(stack.getName().getString(),40);
                action=PowerLore.shorten(details.trigger().isEmpty()?details.description():details.trigger()+" · "+details.description(),42);
                shownSeconds=Integer.MIN_VALUE;
            }
        }
        if(details==null) return null;
        var cooldown=client.player.getItemCooldownManager();
        float progress=cooldown.getCooldownProgress(stack,0);
        int ticks=progress<=0?0:durations.getOrDefault(cooldown.getGroup(stack),0);
        int seconds=PowerLore.cooldownSeconds(ticks,progress);
        int state=seconds==0&&progress>0?-1:seconds;
        if (shownSeconds!=state) {
            shownSeconds=state;
            status=seconds>0 ? "Item cooldown · "+seconds+"s" :
                state<0 ? "Item cooldown active" :
                details.listedCooldown().isEmpty()?"No item timer active":"Listed cooldown · "+details.listedCooldown();
            cachedDisplay=new Display(name,action,status,state!=0);
        }
        return cachedDisplay;
    }
}
