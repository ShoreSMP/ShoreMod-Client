package net.shoresmp.core;

import java.util.*;
import java.math.*;
import java.nio.file.*;
import java.nio.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.*;

public final class CoreTest {
    private static int checks;
    private static void check(boolean value, String message) { checks++; if (!value) throw new AssertionError(message); }
    public static void main(String[] args) throws Exception {
        var chained=PowerLore.find(List.of("§7Right-click: chain the nearest enemy,","then steal their speed.","⚡ Cooldown: 18 seconds"));
        check(chained!=null&&chained.trigger().equals("Right-click")&&chained.description().equals("chain the nearest enemy, then steal their speed.")&&chained.listedCooldown().equals("18 seconds"),"configured MultiKits weapon lore");
        var bind=PowerLore.find(List.of("Power (Right-Click): Chain Bind","Cooldown: 2m"));
        check(bind!=null&&bind.trigger().equals("Right-click")&&bind.description().equals("Chain Bind")&&bind.listedCooldown().equals("2m"),"labelled power");
        check(PowerLore.find(List.of("Right-click to open","Available: 15s"))==null,"crate prompt is not a power");
        check(PowerLore.find(List.of("Attack speed: 1.6","Cooldown: 2s"))==null,"cooldown alone does not prove a power");
        check(PowerLore.find(List.of("Ability: Wind Rush")).trigger().isEmpty(),"never invents an unknown gesture");
        check(PowerLore.cooldownSeconds(60,1f/3f)==1&&PowerLore.cooldownSeconds(60,0.35f)==2,"round time up by integer ticks, not floating point noise");
        check(PowerLore.cooldownSeconds(900,0)==0&&PowerLore.cooldownSeconds(0,0.8f)==0,"unobserved or expired timings do not invent seconds");
        var menuFilter=new MenuFrames.FilterCache<String>();
        var menuFavorites=new ArrayList<>(List.of("one"));
        int[] filterRuns={0};
        java.util.function.Function<String,List<String>> menuQuery=q->{filterRuns[0]++;return List.of(q);};
        var firstGrid=menuFilter.get("All"," FPS ",false,menuFavorites,menuQuery);
        check(firstGrid.equals(List.of("fps")),"grid normalizes a query on change");
        for(int frame=0;frame<240;frame++)
            check(menuFilter.get("All"," FPS ",false,menuFavorites,menuQuery)==firstGrid,"steady menu reuses its filtered list");
        menuFavorites.add("two");
        check(menuFilter.get("All"," FPS ",false,menuFavorites,menuQuery)==firstGrid,"favorite changes do not invalidate unfiltered results");
        menuFilter.get("All"," FPS ",true,menuFavorites,menuQuery);
        menuFavorites.remove("one");
        menuFilter.get("All"," FPS ",true,menuFavorites,menuQuery);
        menuFilter.get("Combat"," FPS ",true,menuFavorites,menuQuery);
        menuFilter.get("Combat","ping",true,menuFavorites,menuQuery);
        check(filterRuns[0]==5,"favorite mode, favorite edits, category and search invalidate the grid");
        float slow=0, fast=0;
        for(int f=0;f<6;f++)slow=MenuFrames.smoothScroll(slow,200,1f/30);
        for(int f=0;f<48;f++)fast=MenuFrames.smoothScroll(fast,200,1f/240);
        check(Math.abs(slow-fast)<0.001,"scroll travels the same distance at 30 and 240 FPS");
        check(MenuFrames.smoothScroll(0,200,0.10f)<200,"a long frame does not jump all the way to the scroll target");
        check(MenuFrames.smoothScroll(199.9f,200,1f/60)==200,"scroll comes fully to rest");
        var layoutRandom=new Random(28341);
        for(int test=0;test<2000;test++){
            float height=150+layoutRandom.nextFloat()*70,stride=height+14;
            int rows=layoutRandom.nextInt(120);
            float view=40+layoutRandom.nextFloat()*390,scroll=layoutRandom.nextFloat()*rows*stride;
            int start=MenuFrames.firstCandidateRow(scroll,stride,height,rows),end=MenuFrames.endCandidateRow(scroll,view,stride,rows);
            check(start<=end&&end<=rows,"candidate rows stay in bounds");
            check(end-start<=7,"grid visits only near-visible rows regardless of overall size");
            for(int row=0;row<rows;row++){
                float y=200+row*stride-scroll;
                if(y+height>=200&&y<=200+view)check(row>=start&&row<end,"a visible row is never culled");
            }
        }
        long[] tick={10_000_000};
        var watch=new Stopwatch(()->tick[0]);
        watch.startStop(); tick[0]+=1_234_567_890;
        check(watch.milliseconds()==1234,"stopwatch uses monotonic milliseconds");
        watch.pauseResume(); tick[0]+=8_000_000_000L;
        check(watch.milliseconds()==1234,"paused time is excluded");
        watch.pauseResume(); tick[0]+=1_000_000_000L; watch.startStop();
        check(watch.milliseconds()==2234,"stopping retains the result");
        watch.startStop(); check(watch.milliseconds()==0,"restarting begins a fresh run");
        watch.reset(); tick[0]+=1_000_000; check(watch.milliseconds()==0,"reset leaves timer idle");
        check(Stopwatch.display(3_661_007,true).equals("1:01:01.007"),"multi-hour millisecond format");
        check(Stopwatch.display(59_999,false).equals("00:59"),"whole seconds mode");
        var wallpaper=Files.createTempFile("shore-menu-test-", ".png");
        try {
            var source=new BufferedImage(3600,900,BufferedImage.TYPE_INT_ARGB); source.setRGB(0,0,0xFF55AAFF);
            ImageIO.write(source,"png",wallpaper.toFile()); source.flush();
            var resized=MenuImages.read(wallpaper);
            check(resized.getWidth()==2048 && resized.getHeight()==512,"menu PNG preserves aspect ratio and caps texture size");
            resized.flush(); Files.writeString(wallpaper,"invalid png");
            boolean rejected=false; try { MenuImages.read(wallpaper); } catch(IOException expected) { rejected=true; }
            check(rejected,"invalid background image is rejected");
        } finally { Files.deleteIfExists(wallpaper); }
        var multiline=ChatSenders.match("[SEAMAN] Nolan\nhello world",List.of("Nolan"));
        check(multiline!=null&&multiline.start()==9,"multiline sender is located after rank");
        check(ChatSenders.sender("[VIP] .Bedrock\nhello",List.of(".Bedrock")).equals(".Bedrock"),"Bedrock name in multiline header");
        check(ChatSenders.match("Server broadcast\nNolan: hi",List.of("Nolan"))==null,"multiline body is not mistaken for a sender");
        check(ChatSenders.match("Nolan mentioned Alex\nhello",List.of("Nolan"))==null,"only terminal header names qualify");
        var aliases=List.of("Alex","Nolan","BuilderNick");
        for(String header:List.of("<Alex> hello","[Royal] Alex: hello","[Royal] Alex \u00bb hello","[Royal] Alex \u276f hello","[Royal] Alex \u2192 hello","[Royal] Alex \u279c hello","[Royal] Alex \u2022 hello","[12:30] [Royal] Alex: hello","VIP | Alex: hello","Alex -> hello","\u00a7b[Royal] \u00a7fAlex \u27a4 hello"))
            check("Alex".equals(ChatSenders.sender(header,aliases)),"formatted sender: "+header);
        check("BuilderNick".equals(ChatSenders.sender("[Captain] ~BuilderNick: hi",aliases)),"nickname header");
        check("BuilderNick".equals(ChatSenders.displayAlias("\u00a76[Captain] ~BuilderNick")),"ranked tab nickname alias");
        check(ChatSenders.sender("Server: Alex: hello",aliases)==null,"system body cannot impersonate sender");
        check(ChatSenders.sender("Unknown: Nolan said hi",aliases)==null,"mentioned player is not sender");
        check(ChatSenders.sender("NotAlex: hello",aliases)==null,"sender names require token boundaries");
        check(ChatSenders.sender("",aliases)==null,"empty messages are safe");
        for(int gui:new int[]{1,2,3,4,6}){
            float normal=HudScale.guiUnits(1080,gui,100,100)*gui;
            float smaller=HudScale.guiUnits(1080,gui,50,100)*gui;
            check(Math.abs(normal-1.5f)<0.0001f,"HUD physical size is independent of Minecraft GUI zoom");
            check(Math.abs(smaller-normal/2)<0.0001f,"overall HUD size shrinks complete geometry by half");
            check(Math.abs(HudScale.guiUnits(1080,gui,100,50)*gui-smaller)<0.0001f,"per-element scaling uses the same box/icon/text geometry");
        }
        check(HudMode.fromConnection("play.shoresmp.net:25565","ShoreSMP • Shop Survival",HudMode.DEFAULT)==HudMode.SHOP,"explicit mode in sidebar");
        check(HudMode.fromConnection("play.shoresmp.net","ShoreSMP",HudMode.fromCommands(List.of("help","multikitscore:kit")))==HudMode.MULTIKITS,"namespaced backend mode");
        check(HudMode.fromConnection("PLAY.SHORESMP.NET.","ShoreSMP • Shop Survival",HudMode.MULTIKITS)==HudMode.SHOP,"explicit current sidebar beats earlier backend evidence");
        check(HudMode.fromConnection("play.shoresmp.net","not multikits",HudMode.DEFAULT)==HudMode.DEFAULT,"no loose mode substring matching");
        check(HudMode.fromConnection("shoresmp.net.invalid","MultiKits",HudMode.MULTIKITS)==HudMode.DEFAULT,"non-Shore servers cannot trigger auto mode");
        check(HudMode.fromConnection("shopsurvival.shoresmp.net",null,HudMode.DEFAULT)==HudMode.SHOP,"dedicated mode address as fallback");
        check(HudMode.fromConnection("play.shoresmp.net",null,HudMode.fromCommands(List.of("multikits","core:kit")))==HudMode.DEFAULT,"generic shortcuts are not reliable evidence");
        check(HudMode.active(false,HudMode.SHOP,HudMode.MULTIKITS)==HudMode.DEFAULT,"disabled profiles inherit default");
        check(HudMode.active(true,HudMode.SHOP,HudMode.DEFAULT)==HudMode.DEFAULT,"explicit Default overrides automatic detection");
        check(HudMode.active(true,HudMode.DEFAULT,HudMode.MULTIKITS)==HudMode.MULTIKITS,"manual selection works when mode is unknown");
        check(Payments.amount("5b").equals(new BigDecimal("5000000000.00")),"billion input expands exactly");
        check(Payments.amount("2.5M").equals(new BigDecimal("2500000.00")),"case-insensitive decimal suffix");
        for(String n:List.of("0.01","999.99","1k","1.25m","5b","1t","1000t","5.000000001b")){
            var amount=Payments.amount(n);check(Payments.amount(Payments.format(amount)).compareTo(amount)==0,"compact display is exact: "+n);
        }
        check(Payments.format(Payments.amount("5b")).equals("5b"),"round billions display without zeros");
        for(String bad:List.of("-5b","5bb","1e9","1001t","0b","0.001","1;op","999999999999999999999b")){
            try{Payments.amount(bad);throw new AssertionError("Invalid compact amount accepted");}catch(IllegalArgumentException expected){checks++;}
        }
        check(Wire.isHello(Wire.hello()),"server accepts exact hello");
        check(!Wire.isHello(null)&&!Wire.isHello(Wire.clip("reason")),"client cannot issue a clip instruction");
        check(!Wire.isHello(Wire.roster(1,List.of()).getFirst()),"client cannot issue a roster");
        var fuzz=new Random(713);for(int i=0;i<2000;i++){byte[] data=new byte[fuzz.nextInt(0,100)];fuzz.nextBytes(data);check(Wire.isHello(data)==(data.length==2&&data[0]==1&&data[1]==0),"hello gate rejects arbitrary packets");}
        var pixels=new PixelCanvas(null);pixels.begin();pixels.line(0,0,31,31,0xFF12AB34);pixels.end();
        check(pixels.get(0,0)==0xFF12AB34&&pixels.get(31,31)==0xFF12AB34,"painting fills a continuous stroke");
        pixels.undo();check(pixels.get(0,0)==0,"undo reverts entire stroke");pixels.redo();check(pixels.get(31,31)==0xFF12AB34,"redo restores stroke");
        pixels.clear();pixels.undo();check(pixels.get(31,31)==0xFF12AB34,"clear can be undone");
        var copied=pixels.copy();copied[0]=0;check(pixels.get(0,0)==0xFF12AB34,"saved snapshots cannot mutate canvas");
        pixels.line(-1,0,999,999,0);check(pixels.get(31,31)==0xFF12AB34,"out of bounds strokes are ignored");
        var worldSync = new WorldSyncEstimator();
        long sec = 1_000_000_000L;
        check(Double.isNaN(worldSync.ticksPerSecond(0)), "world sync does not guess before samples");
        worldSync.observe(1000, 0);
        worldSync.observe(1020, sec + 220_000_000);
        worldSync.observe(1040, 2 * sec - 250_000_000);
        check(Double.isNaN(worldSync.ticksPerSecond(2 * sec)), "short, jittery span displays no estimate");
        worldSync.observe(1060, 3 * sec);
        check(worldSync.ticksPerSecond(3 * sec) == 20, "jitter inside the sampling span cancels out");
        worldSync.observe(1060, 5 * sec);
        check(Double.isNaN(worldSync.ticksPerSecond(9 * sec)), "duplicates do not extend a stale estimate");
        worldSync.observe(20, 9 * sec);
        check(Double.isNaN(worldSync.ticksPerSecond(9 * sec)), "world time rollback re-primes sampling");
        for (int i = 1; i <= 12; i++) worldSync.observe(20L * (i + 1), (9 + 2L * i) * sec);
        check(worldSync.ticksPerSecond(33 * sec) == 10, "sustained slow game time stays visible after the ring wraps");
        worldSync.observe(300, 39 * sec);
        check(Double.isNaN(worldSync.ticksPerSecond(39 * sec)), "receiving packets after a stale gap starts a new window");
        worldSync.clear();
        for (int i = 0; i <= 3; i++) worldSync.observe(10_000L * i, i * sec);
        check(Double.isNaN(worldSync.ticksPerSecond(3 * sec)), "impossible world time discontinuities are not displayed as ticks per second");
        worldSync.clear();
        check(Double.isNaN(worldSync.ticksPerSecond(3 * sec)), "session clear never retains earlier estimates");
        var budget=new CaptureBudget();int captures=0;
        for(long now=1;now<1_000_000_000L;now+=8_333_333L){budget.observe(now);if(budget.allow(now,30,1920L*1080,true))captures++;}
        check(captures>0&&captures<=9,"protected recording is capped near eight readbacks per second");
        budget.reset();int highRate=0;for(long now=1;now<1_000_000_000L;now+=1_000_000L){budget.observe(now);if(budget.allow(now,60,1920L*1080,false))highRate++;}
        check(highRate>=58&&highRate<=60,"explicit high-rate mode supports sixty capture requests per second");
        budget.reset();long resumedAt=180_000_000_000L;
        check(budget.allow(resumedAt,8,1920L*1080,true)&&!budget.allow(resumedAt+1,8,1920L*1080,true),"first capture reserves a full interval");
        check(budget.allow(resumedAt+2_000_000_000L,8,1920L*1080,true)&&!budget.allow(resumedAt+2_000_000_001L,8,1920L*1080,true),"resuming from a menu avoids a catch-up readback");
        budget.reset();check(!budget.allow(1,30,33_177_600,true),"oversized framebuffers cannot allocate giant capture images");
        budget.reset();budget.requested(100_000_000L);check(budget.allow(1,30,1920L*1080,true)&&!budget.allow(500_000_001L,30,1920L*1080,true),"costly GPU requests force longer capture intervals");
        budget.reset();for(long now=1;now<10_000_000_000L;now+=66_666_667L)budget.observe(now);
        check(!budget.allow(10_000_000_000L,30,1920L*1080,true),"recording pauses when rendering is already very slow");
        var importSource=Files.createTempFile("crosshair-input-",".png");
        try{
            var large=new BufferedImage(1024,512,BufferedImage.TYPE_INT_ARGB);large.setRGB(0,0,0xFF50A7FF);ImageIO.write(large,"png",importSource.toFile());
            var normalized=CrosshairImages.read(importSource);
            check(normalized.getWidth()<=256&&normalized.getHeight()<=256,"large images are downsampled before activation");
            check(normalized.getWidth()==normalized.getHeight()&&(normalized.getRGB(0,64)&0xFFFFFF)==0x50A7FF&&(normalized.getRGB(0,64)>>>24)>0&&(normalized.getRGB(10,10)>>>24)==0,"thin pixels, aspect ratio, color and transparency survive image import");
            Files.writeString(importSource,"not an image");try{CrosshairImages.read(importSource);throw new AssertionError("Invalid image accepted");}catch(IOException expected){checks++;}
        }finally{Files.deleteIfExists(importSource);}
        check(SettingValues.integer("173",50,250).orElse(-1)==173,"custom values need not follow slider increments");
        for(String bad:List.of("", "-1", "251", "NaN", "1e2", "999999999", "73px"))
            check(SettingValues.integer(bad,50,250).isEmpty(),"invalid numeric draft is rejected");
        check(SettingValues.integer("50",50,250).isPresent()&&SettingValues.integer("250",50,250).isPresent(),"inclusive value limits");
        check(SettingValues.color("#12aB34").orElse(-1)==0x12AB34,"custom hex color");
        check(SettingValues.color("ABCDEF").orElse(-1)==0xABCDEF,"hex without hash");
        for(String bad:List.of("", "#", "FFFFFFF", "GGGGGG", "#FF", "0xFFFFFF"))check(SettingValues.color(bad).isEmpty(),"invalid colors rejected");
        check(SettingValues.brightness(0.4,0)==0.4,"zero boost preserves brightness");
        check(SettingValues.brightness(0.4,100)==16,"fullbright is bounded");
        check(SettingValues.brightness(0.4,999)==16,"edited config cannot exceed fullbright cap");
        check(Double.isFinite(SettingValues.brightness(Double.NaN,50)),"invalid base gamma cannot reach renderer");
        for(int i=1;i<=100;i++)check(SettingValues.brightness(0.4,i)>=SettingValues.brightness(0.4,i-1),"brightness strength is monotonic");
        check(ModUpdates.newer("0.2.10-dev","0.2.9-dev"),"update numeric ordering");
        check(!ModUpdates.newer("0.2.8-dev","0.2.8-dev"),"same version not newer");
        check(!ModUpdates.newer("0.2.7-dev","0.2.8-dev"),"no downgrade notice");
        check(ModUpdates.newer("0.2.8","0.2.8-dev"),"stable newer than development");
        check(!ModUpdates.newer("0.2.8-dev","0.2.8"),"development older than stable");
        check(!ModUpdates.newer("bad","0.2.8"),"invalid version ignored");
        check(ModUpdates.isRequest(ModUpdates.request()),"update request roundtrip");
        check(!ModUpdates.isRequest(new byte[]{1,0,0}),"bounded request");
        var notice=new ModUpdates.Notice("0.2.9-dev","https://shoresmp.net/download");
        check(ModUpdates.decode(ModUpdates.encode(notice)).equals(notice),"update notice roundtrip");
        for(String url:List.of("javascript:alert(1)","http://shoresmp.net","https://user@shoresmp.net","https://shoresmp.net:444"))check(!ModUpdates.validUrl(url),"blocked update URL");
        check(ModUpdates.validUrl(""),"download link optional");
        byte[] updateBytes=ModUpdates.encode(notice);
        try{ModUpdates.decode(Arrays.copyOf(updateBytes,updateBytes.length+1));throw new AssertionError("trailing update data accepted");}catch(IOException expected){checks++;}
        try{ModUpdates.decode(new byte[]{1,1,0,0});throw new AssertionError("truncated update accepted");}catch(IOException expected){checks++;}
        check(TextureSeed.scramble(123,456)==TextureSeed.scramble(123,456),"stable texture variation while enabled");
        check(TextureSeed.scramble(123,456)!=TextureSeed.scramble(123,789),"a fresh toggle seed changes texture variation");
        check(TextureSeed.scramble(123,456)!=TextureSeed.scramble(124,456),"texture positions remain distinct");
        var rotations=new HashSet<Long>();for(int i=0;i<256;i++)rotations.add(TextureSeed.scramble(i,456)&3);
        check(rotations.size()==4,"all rotation choices available");
        var users = new ArrayList<Wire.User>();
        for (int i = 0; i < 1250; i++) users.add(new Wire.User(UUID.randomUUID(), "Player" + i));
        var pages = new ArrayList<>(Wire.roster(3, users)); Collections.reverse(pages);
        var roster = new Roster();
        for (byte[] page : pages) roster.accept(Wire.decode(page));
        check(roster.users().size() == 1250, "paginated roster");
        var snapshot=roster.users();roster.accept(Wire.decode(pages.getFirst()));check(roster.users()==snapshot,"unchanged presence heartbeat avoids rebuilding the snapshot");
        roster.accept(Wire.decode(Wire.roster(2, List.of()).getFirst()));
        check(roster.users().size() == 1250, "stale snapshot ignored");
        roster.accept(Wire.decode(Wire.roster(4, List.of()).getFirst()));
        check(roster.users().isEmpty(), "empty snapshot clears");
        check(Wire.decode(Wire.hello()).op() == Wire.HELLO, "hello roundtrip");
        check(Wire.decode(Wire.clip("bug abusing")).reason().equals("bug abusing"), "clip roundtrip");
        try { Wire.decode(new byte[]{1,0,9}); throw new AssertionError("trailing accepted"); } catch (IOException expected) { checks++; }
        try { Wire.decode(new byte[]{1,1}); throw new AssertionError("truncated accepted"); } catch (IOException expected) { checks++; }
        var three = users.subList(0, 3);
        for (int seed = 0; seed < 500; seed++) {
            var plan = Payments.split(three, Payments.amount("10.01"), new Random(seed));
            check(Payments.total(plan).equals(new BigDecimal("10.01")), "rain conserves budget");
            check(plan.stream().allMatch(p -> p.amount().signum() > 0), "positive shares");
        }
        check(Payments.total(Payments.split(three, Payments.amount("10"), null)).equals(new BigDecimal("10.00")), "split conserves budget");
        for (String invalid : List.of("-1", "0", "NaN", "1e5", "1.001", "x", "1;pay")) {
            try { Payments.amount(invalid); throw new AssertionError("amount accepted"); } catch (IllegalArgumentException expected) { checks++; }
        }
        var triggers = List.of("blacklisted modifications", "bug abusing", "banned");
        var editedPhrases = new ArrayList<>(List.of("suspended"));
        check(PunishmentMatcher.matches("Suspended", editedPhrases),"configured phrase matches");
        editedPhrases.set(0,"removed");
        check(!PunishmentMatcher.matches("suspended", editedPhrases) && PunishmentMatcher.matches("removed", editedPhrases),"editing phrases refreshes compiled matchers");
        check(PunishmentMatcher.matches("§cBLACKLISTED MODIFICATIONS", triggers), "formatted trigger");
        check(!PunishmentMatcher.matches("You are unbanned", triggers), "word boundaries");
        var personalReasons=List.of("blacklisted modifications","bug abusing","cheating","exploiting","banned");
        for(String message:List.of(
            "You have been banned. Reason: blacklisted modifications",
            "[ShoreSMP] You were permanently banned for bug abusing",
            "\u00a7cYou are banned!\nReason: Bug Abusing",
            "You\u2019re temporarily banned for cheating",
            "Your account has been suspended for exploiting",
            "You have been sent back to the hub. Reason: bug abusing",
            "You were returned to the lobby for blacklisted modifications",
            "ExamplePlayer was banned for bug abusing",
            "[ShoreSMP] Player ExamplePlayer has been banned for cheating",
            "Player: ExamplePlayer\nReason: bug abusing",
            "Target: EXAMPLEPLAYER\nReason: blacklisted modifications"))
            check(PunishmentTarget.matchesChat(message,personalReasons,"ExamplePlayer"),"personal punishment: "+message);
        for(String message:List.of(
            "[Staff] OtherPlayer was banned for bug abusing",
            "[ShoreSMP] [STAFF] OtherPlayer was banned for blacklisted modifications",
            "OtherPlayer was banned by ExamplePlayer for cheating",
            "ExamplePlayer banned OtherPlayer for bug abusing",
            "You banned OtherPlayer for blacklisted modifications",
            "You have banned OtherPlayer for cheating",
            "Player: OtherPlayer\nStaff: ExamplePlayer\nReason: bug abusing",
            "Target: OtherPlayer\nReason: blacklisted modifications",
            "ExamplePlayer2 was banned for bug abusing",
            "OtherPlayer: You have been banned for cheating",
            "[Staff] You have been banned for cheating",
            "[Staff] ExamplePlayer was banned for bug abusing",
            "Staff report: ExamplePlayer was banned for cheating",
            "Reason: blacklisted modifications",
            "bug abusing",
            "You are unbanned",
            "You have been sent to the hub for scheduled maintenance"))
            check(!PunishmentTarget.matchesChat(message,personalReasons,"ExamplePlayer"),"staff/other-player message: "+message);
        check(!PunishmentTarget.matchesChat(null,personalReasons,"ExamplePlayer"),"null personal message");
        check(!PunishmentTarget.matchesChat("Player: Other\nReason: cheating",personalReasons,null),"missing player identity");
        check(PunishmentMatcher.matches("Reason: blacklisted modifications",personalReasons),"disconnect reason remains sufficient");
        var ring = new FrameRing(30, 20);
        ring.add(new FrameRing.Frame(10,new byte[8],2,2)); ring.add(new FrameRing.Frame(20,new byte[8],2,2)); ring.add(new FrameRing.Frame(45,new byte[8],2,2));
        check(ring.snapshot(45).size() == 2, "ring bounds");
        check(ring.snapshot(19).isEmpty(), "snapshot excludes future frames");
        ring.add(new FrameRing.Frame(50,new byte[8],4,4)); check(ring.snapshot(50).size()==1, "resize reset");
        ring.add(new FrameRing.Frame(55,new byte[1],4,4),6);
        ring.add(new FrameRing.Frame(58,new byte[1],4,4),6);
        check(ring.snapshot(58).size()==2 && ring.snapshot(58,2).size()==1,"configured clip length bounds retention and export");
        var bytes = new ByteArrayOutputStream(); ImageIO.write(new BufferedImage(32,32,BufferedImage.TYPE_INT_RGB), "jpg", bytes);
        var video = Files.createTempFile("shoremod-test-", ".avi");
        try {
            MjpegAvi.write(video,List.of(new FrameRing.Frame(0,bytes.toByteArray(),32,32),new FrameRing.Frame(1_000_000_000L,bytes.toByteArray(),32,32)),10,2_000_000_000L);
            byte[] avi=Files.readAllBytes(video); var buffer=ByteBuffer.wrap(avi).order(ByteOrder.LITTLE_ENDIAN);
            check(new String(avi,0,4).equals("RIFF"), "AVI signature");
            check(buffer.getInt(4)==avi.length-8, "RIFF size");
            check(buffer.getInt(48)==20, "AVI frame count");
            String text=new String(avi,java.nio.charset.StandardCharsets.ISO_8859_1);
            check(text.contains("movi") && text.contains("idx1") && text.contains("MJPG"), "AVI stream and index");
            MjpegAvi.write(video,List.of(new FrameRing.Frame(0,bytes.toByteArray(),32,32)),60,2_000_000_000L);
            var highFpsAvi=ByteBuffer.wrap(Files.readAllBytes(video)).order(ByteOrder.LITTLE_ENDIAN);
            check(highFpsAvi.getInt(48)==120&&highFpsAvi.getInt(32)==1_000_000/60,"sixty FPS AVI declares correct timing and frame count");
        } finally { Files.deleteIfExists(video); }
        System.out.println("PASS: " + checks + " core checks");
    }
}

