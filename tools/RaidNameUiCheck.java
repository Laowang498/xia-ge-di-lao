import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.net.HttpStatus;
import com.shatteredpixel.shatteredpixeldungeon.*;
import com.shatteredpixel.shatteredpixeldungeon.desktop.DesktopPlatformSupport;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTroop;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.HomeSnapshot;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidNet;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidProfile;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.bot.BotHomeCatalog;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HomeScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.WndRaidSearch;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.utils.FileUtils;

import java.io.File;
import java.lang.reflect.*;
import java.util.List;

/** Hidden desktop GL test. Run only from a fresh, isolated working directory. */
public class RaidNameUiCheck {
    static int names;
    static int refusedRequests, gold, attacks;
    static HomeSnapshot opponent;
    static Throwable failure;
    static void check(boolean value, String label) {
        if (!value) throw new AssertionError(label);
        System.out.println("PASS " + label);
    }
    static <T> T window(Class<T> type) throws Exception {
        Field field = Group.class.getDeclaredField("members");
        field.setAccessible(true);
        for (Object item : (List<?>)field.get(Game.scene())) {
            if (type.isInstance(item)) return type.cast(item);
        }
        return null;
    }
    static void attack() throws Exception {
        Field field = HomeScene.class.getDeclaredField("raidBtn");
        field.setAccessible(true);
        Object btn = field.get(Game.scene());
        Method click = btn.getClass().getDeclaredMethod("onClick");
        click.setAccessible(true);
        click.invoke(btn);
    }
    static void submit(String name) throws Exception {
        WndTextInput input = window(WndTextInput.class);
        check(input != null, "name editor open");
        Field box = WndTextInput.class.getDeclaredField("textBox");
        box.setAccessible(true);
        com.watabou.noosa.TextInput editor = (com.watabou.noosa.TextInput)box.get(input);
        if (names == 0) check("Camp".equals(editor.getText()), "camp nickname prefilled");
        editor.setText(name);
        check(name.equals(editor.getText()), "editor accepts replacement text");
        editor.enterPressed();
    }
    static void mock(Net.HttpRequest req, Net.HttpResponseListener listener) {
        String url = req.getUrl();
        boolean naming = url.contains("/raid/name?");
        if (naming) names++;
        boolean refused = url.contains("/raid/search") || url.contains("/raid/start?");
        if (refused) refusedRequests++;
        int status = refused ? 403 : naming && names == 1 ? 429 : naming && names == 2 ? 409 : 200;
        String body = refused ? "UPDATE_REQUIRED" : status == 429 ? "COOLDOWN" : status == 409 ? "TAKEN" : naming ? "OK\tMyHome\t0"
                : url.contains("/base?") ? "OK" : "";
        listener.handleHttpResponse((Net.HttpResponse)Proxy.newProxyInstance(Net.class.getClassLoader(),
                new Class[]{Net.HttpResponse.class},(p,m,a)-> {
                    if ("getStatus".equals(m.getName())) return new HttpStatus(status);
                    if ("getResultAsString".equals(m.getName())) return body;
                    return null;
                }));
    }
    static void checkRefusal(WndRaidSearch search, int expected) throws Exception {
        Field notice = WndRaidSearch.class.getDeclaredField("refreshMessage");
        notice.setAccessible(true);
        check(refusedRequests == expected && WndRaidSearch.UPDATE_REQUIRED.equals(notice.get(search)),
                "server refusal displays update notice without retry");
        List<String> owners = search.shownOwners();
        check(!owners.isEmpty() && owners.stream().allMatch(BotHomeCatalog::isBot), "only local bots remain");
        check(HomeData.amount("gold")==gold && HomeData.raidAttacksLeft(System.currentTimeMillis())==attacks,
                "no gold or attack spent");
    }

    static void testVersion(int frame, String mode) throws Exception {
        if (frame == 40) {
            RaidProfile.adopt("MyHome",0);
            if (HomeData.armyCap()==0) HomeData.buildings().add(new HomeBuilding(HomeBuilding.Type.BARRACKS,4,4,3,3));
            HomeData.registerTroopUnit(HomeTroop.SOLDIER);
            gold = HomeData.amount("gold");
            attacks = HomeData.raidAttacksLeft(System.currentTimeMillis());
            opponent = HomeSnapshot.capture("Enemy");
            opponent.owner = "other-player";
            Method open = HomeScene.class.getDeclaredMethod("openRaid");
            open.setAccessible(true);
            open.invoke(Game.scene());
        }
        if (frame != 43 && frame != 51 && frame != 59 && frame != 67) return;
        WndRaidSearch search = window(WndRaidSearch.class);
        if (frame > 43) checkRefusal(search,(frame-43)/8);
        if (frame == 67) {
            System.out.println("PASS version UI " + mode);
            Gdx.app.exit();
            return;
        }
        if (frame > 43) {
            RaidNet.SearchResult old = new RaidNet.SearchResult();
            old.candidates.add(opponent);
            search.showResults(old);
        }
        if (frame == 59) {
            Method start = HomeScene.class.getDeclaredMethod("tryStartRaid",WndRaidSearch.class,HomeSnapshot.class,
                    List.class,int[].class,boolean.class);
            start.setAccessible(true);
            start.invoke(Game.scene(), search, opponent, HomeData.troopUnits().subList(0,1), new int[0], true);
        } else {
            Method find = HomeScene.class.getDeclaredMethod("searchRaid",WndRaidSearch.class,boolean.class);
            find.setAccessible(true);
            find.invoke(Game.scene(), search, frame==51);
        }
    }
    public static void main(String[] args) throws Exception {
        File save = new File(".").getCanonicalFile();
        if (!save.getName().startsWith("ui-") || new File("raid").exists()) throw new IllegalStateException("Use isolated ui-* directory");
        FileUtils.setDefaultFileProperties(Files.FileType.Absolute, save + File.separator);
        SPDSettings.set(new Lwjgl3Preferences(new FileHandle(new File(save,"settings.xml"))));
        SPDSettings.scale(4);
        Game.version = "test";
        Game.versionCode = 999;
        System.setProperty("jump.home","1");
        boolean portrait = !"wide".equals(args[0]);
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.disableAudio(true);
        config.setWindowedMode(portrait ? ("narrow".equals(args[0]) ? 280 : 360) : 1000, portrait ? 680 : 600);
        new Lwjgl3Application(new ShatteredPixelDungeon(new DesktopPlatformSupport(){
            @Override public void updateSystemUI(){}
            @Override public boolean isDesktop(){ return !portrait; }
        }){
            int frames;
            @Override public void create(){
                Gdx.net = (Net)Proxy.newProxyInstance(Net.class.getClassLoader(), new Class[]{Net.class}, (p,m,a)->{
                    if (m.getName().equals("sendHttpRequest")) mock((Net.HttpRequest)a[0], (Net.HttpResponseListener)a[1]);
                    return m.getReturnType()==boolean.class ? false : null;
                });
                super.create();
            }
            @Override public void render(){
                try {
                    super.render();
                    if (args.length > 1 && "--version".equals(args[1]) && frames >= 20) {
                        testVersion(++frames,args[0]);
                        return;
                    }
                    switch (++frames) {
                        case 20:
                            HomeData.finishTutorial();
                            GardenData.setPlayerName("Camp");
                            Game.switchScene(HomeScene.class);
                            break;
                        case 40:
                            check(names == 0 && RaidProfile.name().isEmpty(),"camp nickname never submitted in background");
                            attack();
                            break;
                        case 44:
                            check(names == 0, "attack opens editor before network request");
                            submit("Camp");
                            break;
                        case 50:
                            check(names == 1 && RaidProfile.name().isEmpty(),"legacy cooldown reopens input without retry loop");
                            submit("Second");
                            break;
                        case 56:
                            check(names == 2, "taken name requires manual confirmation");
                            submit("MyHome");
                            break;
                        case 62:
                            check("MyHome".equals(RaidProfile.name()) && RaidProfile.renameAt()==0,"first registration complete");
                            check(window(WndTextInput.class)==null, "editor closed");
                            window(WndRaidSearch.class).hide();
                            RaidProfile.adopt("MyHome",System.currentTimeMillis());
                            attack();
                            break;
                        case 66:
                            check(window(WndRaidSearch.class)!=null && window(WndTextInput.class)==null && names==3,
                                    "active rename cooldown allows raid search");
                            System.out.println("PASS UI " + args[0]);
                            Gdx.app.exit();
                    }
                } catch (Throwable t) {
                    failure=t;
                    Gdx.app.exit();
                }
            }
        },config);
        if (failure!=null) throw new AssertionError(failure);
    }
}
