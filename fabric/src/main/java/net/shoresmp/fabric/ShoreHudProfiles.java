package net.shoresmp.fabric;

import com.mojang.brigadier.CommandDispatcher;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.shoresmp.core.HudMode;

final class ShoreHudProfiles {
    private ShoreHudProfiles(){}
    private static HudMode commandMode=HudMode.DEFAULT, detected=HudMode.DEFAULT, override;
    private static Object connection, lastTitle, lastServer;
    private static int sidebarDelay;
    private static String subtitle;
    private static boolean detectionDirty=true;

    static final class Layout {
        // Missing keys, and sentinel position/scale, inherit live defaults.
        Map<String,Boolean> visibility=new HashMap<>();
        int corner=-1, scale=0;
        void validate(){
            corner=Math.clamp(corner,-1,3);scale=scale<=0?0:Math.clamp(scale,50,250);
            if(visibility==null)visibility=new HashMap<>();
            visibility.values().removeIf(java.util.Objects::isNull);
        }
        int choice(String id){
            Boolean state=visibility.get(id);return state==null?0:state?1:2;
        }
        void set(String id,int choice){
            if(choice==0)visibility.remove(id);else visibility.put(id,choice==1);
        }
    }

    static void clear(){
        commandMode=HudMode.DEFAULT;detected=HudMode.DEFAULT;override=null;
        connection=null;lastTitle=null;lastServer=null;subtitle=null;
        detectionDirty=true;sidebarDelay=0;
    }

    private static void connection(MinecraftClient client){
        var handler=client.getNetworkHandler();
        if(connection!=handler){clear();connection=handler;}
    }

    static void receiveCommands(CommandDispatcher<?> dispatcher){
        connection(MinecraftClient.getInstance());
        commandMode=HudMode.fromCommands(dispatcher.getRoot().getChildren().stream().map(node->node.getName()).toList());
        detectionDirty=true;
    }

    static void tick(MinecraftClient client){
        connection(client);
        Config c=ShoreClient.config;
        if(c==null||!c.hudProfilesEnabled||client.world==null||connection==null)return;
        if(!detectionDirty&&sidebarDelay++<9)return;
        sidebarDelay=0;
        var server=client.getCurrentServerEntry();
        String address=server==null?null:server.address;
        var objective=client.world.getScoreboard().getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
        var title=objective==null?null:objective.getDisplayName();
        if(title!=lastTitle){lastTitle=title;subtitle=title==null?null:title.getString();detectionDirty=true;}
        if(detectionDirty||server!=lastServer){
            lastServer=server;
            detected=HudMode.fromConnection(address,subtitle,commandMode);
            detectionDirty=false;
        }
    }

    static Layout active(MinecraftClient client,Config c){
        HudMode mode=HudMode.active(c.hudProfilesEnabled,detected,override);
        if(client.getNetworkHandler()!=connection||client.world==null)return null;
        return switch(mode){
            case MULTIKITS->c.hudMultiKits;
            case SHOP->c.hudShopSurvival;
            default->null;
        };
    }

    static boolean enabled(Layout layout,String id,boolean fallback){
        if(layout==null)return fallback;
        Boolean chosen=layout.visibility.get(id);
        return chosen==null?fallback:chosen;
    }
    static int corner(Layout layout,int fallback){return layout==null||layout.corner<0?fallback:layout.corner;}
    static int scale(Layout layout,int fallback){return layout==null||layout.scale==0?fallback:layout.scale;}

    private static String status(){
        if(!ShoreClient.config.hudProfilesEnabled)return "Default (profiles off)";
        return HudMode.active(true,detected,override).label+(override!=null?" (manual)":detected==HudMode.DEFAULT?" (mode not detected)":" (auto)");
    }

    static void settings(ShoreScreen screen){
        var config=ShoreClient.config;
        screen.section("Active layout");
        screen.info("Current profile","Auto uses the game mode on ShoreSMP. Unknown servers use Default.",ShoreHudProfiles::status);
        screen.choice("Use for this connection","Manual choice clears when you disconnect.",()->override==null?"Auto":override.label,()->{
            connection(MinecraftClient.getInstance());
            override=override==null?HudMode.DEFAULT:switch(override){case DEFAULT->HudMode.MULTIKITS;case MULTIKITS->HudMode.SHOP;case SHOP->null;};
        });
        layout(screen,"MultiKits",config.hudMultiKits);
        layout(screen,"Shop Survival",config.hudShopSurvival);
    }

    private static void layout(ShoreScreen screen,String name,Layout target){
        screen.section(name);
        String[] positions={"Default","Top left","Top right","Bottom left","Bottom right"};
        screen.choice("Position","Default follows your current HUD corner.",()->positions[target.corner+1],()->{
            target.corner=(target.corner+2)%positions.length-1;
            ShoreClient.config.save();
        });
        screen.slider("Size","0 follows your overall HUD size; values under 50 use 50%.",0,250,5,"%",()->target.scale,i->target.scale=i);
        setting(screen,target,"FPS","fps");setting(screen,target,"Ping","ping");
        setting(screen,target,"Coordinates","coords");setting(screen,target,"Biome","biome");
        setting(screen,target,"Clock","clock");setting(screen,target,"Day Counter","days");
        setting(screen,target,"Target HUD","target");setting(screen,target,"Potion Effects","potions");
        setting(screen,target,"CPS","cps");setting(screen,target,"Sprint / Sneak Status","togglesprint");
        setting(screen,target,"Stopwatch","stopwatch");setting(screen,target,"Keystrokes","keystrokes");
        setting(screen,target,"Item Counter","items");setting(screen,target,"Armor Status","armor");
        setting(screen,target,"Custom Power HUD","powerhud");setting(screen,target,"Lag Indicator","lagmeter");
    }

    private static void setting(ShoreScreen screen,Layout target,String name,String id){
        screen.segment(name,"Default follows the module's normal toggle.",new String[]{"Default","Show","Hide"},()->target.choice(id),i->target.set(id,i));
    }
}
