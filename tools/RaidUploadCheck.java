import com.badlogic.gdx.*;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.net.HttpStatus;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.home.*;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.*;
import com.watabou.noosa.Game;
import java.io.File;
import java.lang.reflect.*;
import java.util.*;

/** 隔离客户端 HTTP 边界：使用真实编解码和上传状态机，不发送线上请求。 */
public class RaidUploadCheck {
    static int checks, requests;
    static Net.HttpRequest request;
    static Net.HttpResponseListener pending;
    static String error;
    static int successes;
    static final RaidNet.Cb<Void> cb=new RaidNet.Cb<Void>(){
        public void ok(Void ignored){successes++;error=null;}
        public void fail(String value){error=value;}
    };
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);checks++;System.out.println("PASS "+name);}
    static void clearMemory()throws Exception{
        for(String n:new String[]{"uploadedOwner","uploadedAt"}){
            Field f=RaidNet.class.getDeclaredField(n);f.setAccessible(true);f.set(null,n.equals("uploadedAt")?0L:"");
        }
    }
    static void respond(int code,String body){
        Net.HttpResponse response=(Net.HttpResponse)Proxy.newProxyInstance(Net.HttpResponse.class.getClassLoader(),new Class[]{Net.HttpResponse.class},(p,m,a)->{
            if(m.getName().equals("getStatus"))return new HttpStatus(code);
            if(m.getName().equals("getResultAsString"))return body;
            return null;
        });
        Net.HttpResponseListener l=pending;pending=null;l.handleHttpResponse(response);
    }
    public static void main(String[] args)throws Exception{
        TutorialFlowCheck.main(args);
        if (args.length > 1 && "--defense".equals(args[1])) {
            checkDefenseSettlement();
            return;
        }
        File dir=new File(args[0]).getCanonicalFile();
        Files realFiles=Gdx.files;
        Gdx.files=(Files)Proxy.newProxyInstance(Files.class.getClassLoader(),new Class[]{Files.class},(p,m,a)->{
            if(m.getName().equals("local"))return new FileHandle(new File(dir,(String)a[0]));
            return m.invoke(realFiles,a);
        });
        Gdx.app=(Application)Proxy.newProxyInstance(Application.class.getClassLoader(),new Class[]{Application.class},(p,m,a)->{
            if(m.getName().equals("postRunnable"))((Runnable)a[0]).run();
            return null;
        });
        Gdx.net=(Net)Proxy.newProxyInstance(Net.class.getClassLoader(),new Class[]{Net.class},(p,m,a)->{
            if(m.getName().equals("sendHttpRequest")){requests++;request=(Net.HttpRequest)a[0];pending=(Net.HttpResponseListener)a[1];}
            return null;
        });
        if (args.length > 1 && "--names".equals(args[1])) {
            checkNames();
            return;
        }
        HomeSnapshot s=HomeSnapshot.capture("测试家园");
        RaidNet.uploadBase(s,cb);
        check(requests==1 && RaidNet.uploading(),"first upload starts one request");
        check(request.getUrl().contains("device="+s.owner),"upload URL contains device identity");
        check(HomeSnapshotCodec.decode(request.getContent()).owner.equals(s.owner),"body owner agrees with request");
        RaidNet.uploadBase(s,cb);
        check(requests==1 && "UPLOAD_BUSY".equals(error),"duplicate click cannot issue second request");
        respond(500,"SERVER_ERROR");
        check(!RaidNet.uploading() && RaidNet.uploadRemainingMs()==0 && "HTTP_500".equals(error),"failure restores retry without cooldown");
        RaidNet.uploadBase(s,cb);respond(200,"not a success acknowledgment");
        check(RaidNet.uploadRemainingMs()==0 && "BAD_RESPONSE".equals(error),"unexpected 200 body cannot start cooldown");
        RaidNet.uploadBase(s,cb);
        String firstUrl=request.getUrl();
        respond(200,"OK");
        check(successes==1 && !RaidNet.uploading(),"acknowledged success completes callback");
        check(RaidNet.uploadRemainingMs()>RaidNet.UPLOAD_INTERVAL_MS-5000,"success starts four hour cooldown");
        check(Gdx.files.local("raid/upload.stamp").readString().startsWith(s.owner+"\n"),"cooldown persisted with device identity");
        clearMemory();
        check(RaidNet.uploadRemainingMs()>RaidNet.UPLOAD_INTERVAL_MS-5000,"restart restores shared cooldown");
        int sent=requests;RaidNet.uploadBase(s,cb);RaidNet.publish();
        check(requests==sent && "UPLOAD_COOLDOWN".equals(error),"manual and automatic entry honor same cooldown");
        Gdx.files.local("raid/upload.stamp").writeString(s.owner+"\n"+(System.currentTimeMillis()-RaidNet.UPLOAD_INTERVAL_MS-1),false);
        clearMemory();check(RaidNet.uploadRemainingMs()==0,"expired cooldown restores availability");
        s.resources[0]=123;
        RaidNet.uploadBase(s,cb);
        check(firstUrl.equals(request.getUrl()),"next upload uses same device storage address");
        check(HomeSnapshotCodec.decode(request.getContent()).resources[0]==123,"next upload carries current data");
        pending.failed(new RuntimeException("OFFLINE"));pending=null;
        check(!RaidNet.uploading() && RaidNet.uploadRemainingMs()==0,"transport failure permits retry");
        s.owner="not-this-device";sent=requests;RaidNet.uploadBase(s,cb);
        check("BAD_OWNER".equals(error) && requests==sent,"mismatched snapshot rejected before sending");
        s.owner=GardenData.deviceId();
        Gdx.files.local("raid/upload.stamp").writeString("other-device\n"+System.currentTimeMillis(),false);clearMemory();
        check(RaidNet.uploadRemainingMs()==0,"foreign identity cooldown ignored");
        Gdx.files.local("raid/upload.stamp").writeString(s.owner+"\n"+(System.currentTimeMillis()+10000000),false);clearMemory();
        check(RaidNet.uploadRemainingMs()==0,"future timestamp does not hide button indefinitely");
        Gdx.files.local("raid/upload.stamp").writeString("bad timestamp",false);clearMemory();
        check(RaidNet.uploadRemainingMs()==0,"corrupt or legacy unbound stamp recovers safely");
        Net savedNet=Gdx.net;
        Gdx.net=(Net)Proxy.newProxyInstance(Net.class.getClassLoader(),new Class[]{Net.class},(p,m,a)->{
            if(m.getName().equals("sendHttpRequest"))throw new RuntimeException("sync network failure");
            return null;
        });
        RaidNet.uploadBase(s,cb);
        check(!RaidNet.uploading() && "NETWORK".equals(error) && RaidNet.uploadRemainingMs()==0,"synchronous transport failure clears busy state");
        Gdx.net=savedNet;
        HomeBuilding storage=new HomeBuilding(HomeBuilding.Type.WOOD_STORAGE,1,1,1,2);storage.level=3;
        s.buildings.add(storage);s.resources[0]=30;
        RaidResult r=RaidResult.compute(s,Arrays.asList(storage,storage),false,Collections.emptyList());
        check(r.destroyedCount==1 && r.loss[0]==30 && r.loot[0]==30,"duplicate destruction deduplicated and loot capped to actual resources");
        check(RaidResult.stars(3,10)==1 && RaidResult.stars(6,10)==2 && RaidResult.stars(9,10)==3,"star thresholds match 30 60 90 percent");
        check(RaidResult.compute(s,Collections.emptyList(),true,Collections.emptyList()).stars==3,"destroyed camp grants three stars");
        RaidReport report=RaidReport.of(s,r,"进攻家园");
        check(RaidReport.decode(report.encode()).defenderId.equals(s.owner),"battle report round trip retains recipient identity");
        report.defenderId="different-device";
        int before=HomeData.wood();
        check(!report.applyLocally() && HomeData.wood()==before,"foreign recipient report cannot change local home");
        System.out.println("RaidUploadCheck: "+checks+" checks passed");
    }

    private static final RaidNet.Cb<String> nameCb = new RaidNet.Cb<String>() {
        public void ok(String name) { error=null; successes++; }
        public void fail(String reason) { error=reason; }
    };

    private static void checkNames() throws Exception {
        RaidProfile.clear();
        RaidNet.claimName("营地昵称",nameCb);
        respond(429,"COOLDOWN");
        check("RESTORE_NAME".equals(error) && RaidProfile.name().isEmpty(),
                "legacy cooldown on missing profile requests manual recovery, never a rename timer");
        RaidNet.claimName("原家园",nameCb);
        respond(200,"<html>gateway</html>");
        check("BAD_RESPONSE".equals(error) && RaidProfile.name().isEmpty(),"unexpected 200 cannot register");
        RaidNet.claimName("原家园",nameCb);
        respond(200,"OK\t超长的错误家园名字\t0");
        check("BAD_RESPONSE".equals(error) && RaidProfile.name().isEmpty(),"bad server name cannot be truncated and adopted");
        RaidNet.uploadBase(HomeSnapshot.capture(""),cb);
        Net.HttpResponseListener late=pending;
        RaidNet.claimName("原家园",nameCb);
        check(request.getUrl().contains("mode=initial"),"initial naming has no rename intent");
        respond(200,"OK");
        check(successes==1 && RaidProfile.renameAt()==0,"old success supported without cooldown");
        pending=late;
        respond(409,"NAME_MISMATCH");
        check("原家园".equals(RaidProfile.name()),"late upload cannot erase confirmed name");
        long now=System.currentTimeMillis();
        RaidNet.claimName("新名字",nameCb);
        respond(429,"COOLDOWN\t原家园\t"+now);
        check("COOLDOWN".equals(error) && successes==1 && RaidProfile.renameAt()==now,"real rename denied and synchronized");
        RaidProfile.clear();
        RaidNet.claimName("新名字",nameCb);
        respond(429,"COOLDOWN\t原家园\t"+now);
        check(successes==2 && "原家园".equals(RaidProfile.name()),"lost profile recovers and continues");
        check(RaidProfile.renameRemainMs(now-1)==0 && RaidProfile.renameRemainMs(now)==RaidProfile.RENAME_COOLDOWN_MS
                && RaidProfile.renameRemainMs(now+RaidProfile.RENAME_COOLDOWN_MS)==0,"rename clock limits");
        String owner=GardenData.deviceId();
        Field id=GardenData.class.getDeclaredField("deviceId"); id.setAccessible(true);
        RaidNet.claimName("其他家园",nameCb);
        id.set(null,"another-device");
        respond(200,"OK\t其他家园\t0");
        check("BAD_OWNER".equals(error) && RaidProfile.name().isEmpty(),"device change rejects stale name and cache");
        id.set(null,owner);
        check("原家园".equals(RaidProfile.name()),"original owner retains profile");
        HomeData.reset();
        HomeData.recordRaidAttack(now+10*HomeData.RAID_ATTACK_WINDOW_MS);
        HomeData.recordRaidAttack(now+10*HomeData.RAID_ATTACK_WINDOW_MS);
        check(HomeData.raidAttacksLeft(now)==0 && HomeData.raidAttacksLeft(now+HomeData.RAID_ATTACK_WINDOW_MS)==2,
                "clock rollback expires after a single window");
        checkNetworkBoundaries();
        System.out.println("RaidNameCheck: "+checks+" checks passed");
    }

    private static final class Result<T> implements RaidNet.Cb<T> {
        T value;
        String failure;
        int calls;
        public void ok(T v) { value=v; failure=null; calls++; }
        public void fail(String e) { value=null; failure=e; calls++; }
    }

    private static void checkRaidVersion() {
        int original = Game.versionCode;
        int gold = HomeData.amount("gold");
        String name = RaidProfile.name();
        try {
            Result<RaidNet.SearchResult> result = new Result<>();
            for (boolean refresh : new boolean[]{false, true}) {
                Game.versionCode = refresh ? 1257 : 1256;
                RaidNet.search(100, refresh, result);
                String path = refresh ? "/raid/search/exact?" : "/raid/search?";
                check(request.getUrl().contains(path) && request.getUrl().contains("&gver="+Game.versionCode+"&"),
                        path+" sends the running game version");
                respond(403,"UPDATE_REQUIRED");
                check("UPDATE_REQUIRED".equals(result.failure) && result.value==null && HomeData.amount("gold")==gold,
                        path+" propagates update refusal without a charge or candidates");
            }
            HomeSnapshot target = HomeSnapshot.capture("防守家园");
            target.owner = "other-home";
            Game.versionCode = 1256;
            Result<RaidNet.AttackPermit> permit = new Result<>();
            RaidNet.beginAttack(target,permit);
            check(request.getUrl().contains("/raid/start?") && request.getUrl().contains("&gver=1256&"),
                    "start sends current version independent of target snapshot");
            respond(403,"UPDATE_REQUIRED");
            check("UPDATE_REQUIRED".equals(permit.failure) && permit.value==null && name.equals(RaidProfile.name()),
                    "update refusal never opens combat or resets the player name");
        } finally {
            Game.versionCode = original;
        }
    }

    private static void checkNetworkBoundaries() throws Exception {
        RaidProfile.clear();
        RaidNet.claimName("测试取名",nameCb);
        respond(503,"COOLDOWN");
        check("HTTP_503".equals(error) && RaidProfile.name().isEmpty(),"gateway cannot cause cooldown");
        RaidNet.claimName("测试取名",nameCb);
        respond(429,"");
        check("HTTP_429".equals(error) && RaidProfile.name().isEmpty(),"rate limit is not rename rejection");
        RaidNet.claimName("测试取名",nameCb);
        pending.failed(new RuntimeException("COOLDOWN"));
        check("NETWORK".equals(error),"transport error message is not a business code");
        RaidProfile.adopt("原家园",0);
        checkRaidVersion();
        Result<RaidNet.SearchResult> result=new Result<>();
        RaidNet.search(100,false,result);
        respond(200,"Q 2 0 10 5");
        check("BAD_RESPONSE".equals(result.failure),"a free search cannot charge gold");
        RaidNet.search(100,false,result);
        respond(200,"Q 2 3 10 0");
        check(result.value!=null && result.value.candidates.isEmpty(),"valid empty search");
        HomeSnapshot target=HomeSnapshot.capture("防守家园");
        target.owner="other-home";
        Result<RaidNet.AttackPermit> permit=new Result<>();
        RaidNet.beginAttack(target,permit);
        respond(200,null);
        check("BAD_RESPONSE".equals(permit.failure),"empty body cannot start combat");
        RaidNet.beginAttack(target,permit);
        respond(200,"1 malformed");
        check("BAD_RESPONSE".equals(permit.failure),"invalid ticket cannot start combat");
        RaidNet.beginAttack(target,permit);
        Net.HttpResponseListener duplicate=pending;
        respond(200,"1 "+UUID.randomUUID()+" blockade");
        duplicate.cancelled();
        check(permit.calls==3 && permit.value!=null && permit.value.blockades,"ticket completes exactly once");
        RaidNet.beginAttack(target,permit);
        respond(200,"1");
        check(permit.value!=null && permit.value.ticket.isEmpty() && !permit.value.blockades,
                "legacy server returns only the remaining attack count");
        RaidNet.beginAttack(target,permit);
        respond(409,"NAME_MISMATCH\t恢复档案\t0");
        check("恢复档案".equals(RaidProfile.name()) && permit.value==null,"start restores server profile without entering combat");
        RaidNet.beginAttack(target,permit);
        respond(409,"NEED_NAME");
        check(RaidProfile.name().isEmpty(),"start requests registration for missing server profile");

        Method permanent=RaidNet.class.getDeclaredMethod("permanentReportError",String.class);
        permanent.setAccessible(true);
        check(!(boolean)permanent.invoke(null,"HTTP_429") && !(boolean)permanent.invoke(null,"HTTP_408")
                && (boolean)permanent.invoke(null,"BAD_TICKET"),"transient report failures retained, invalid ticket rejected");
        Net saved=Gdx.net;
        Gdx.net=(Net)Proxy.newProxyInstance(Net.class.getClassLoader(),new Class[]{Net.class},(p,m,a)->{
            if ("sendHttpRequest".equals(m.getName())) throw new RuntimeException("no network");
            return null;
        });
        try {
            HomeBalance.refresh();
            Result<ArrayList<RaidReport>> inbox=new Result<>();
            RaidNet.fetchReports(inbox);
            check(inbox.calls==1 && "NETWORK".equals(inbox.failure),"synchronous failure releases home loading");
            RaidNet.claimName("测试名字",nameCb);
            check("NETWORK".equals(error) && RaidProfile.name().isEmpty(),"synchronous registration failure remains retryable");
        } finally { Gdx.net=saved; }
    }

    private static void checkDefenseSettlement() throws Exception {
        HomeData.reset();
        HomeBuilding wood = new HomeBuilding(HomeBuilding.Type.WOOD_STORAGE, 2, 2, 2, 2);
        HomeBuilding stone = new HomeBuilding(HomeBuilding.Type.STONE_STORAGE, 4, 4, 2, 2);
        HomeBuilding food = new HomeBuilding(HomeBuilding.Type.FOOD_STORAGE, 6, 6, 2, 2);
        wood.level = 3;
        stone.level = 2;
        HomeData.buildings().addAll(Arrays.asList(wood, stone, food));
        HomeSnapshot snapshot = HomeSnapshot.capture("验证家园");
        List<HomeBuilding> destroyed = new ArrayList<>();
        for (HomeBuilding building : snapshot.buildings) {
            if (building.storage()) destroyed.add(building);
        }
        destroyed.add(destroyed.get(0));
        int woodBefore = HomeData.wood();
        int stoneBefore = HomeData.stone();
        int foodBefore = HomeData.food();
        int diamondsBefore = HomeData.amount("diamond");
        RaidResult result = RaidResult.compute(snapshot, destroyed, false, Collections.emptyList());
        check(result.destroyedCount == 3 && result.loss[0] == 75 && result.loss[1] == 50
                && result.loss[2] == 25 && result.loss[3] == 0, "三种仓库分别按 75 / 50 / 25 结算，重复摧毁去重");
        RaidReport report = RaidReport.decode(RaidReport.of(snapshot, result, "进攻验证").encode());
        check(report != null && report.applyLocally(), "战报编解码后可以合并到对应防守方");
        check(wood.damaged && stone.damaged && food.damaged, "合并战报会标记三个仓库为损坏");
        check(HomeData.wood() == woodBefore - 75 && HomeData.stone() == stoneBefore - 50
                && HomeData.food() == foodBefore - 25 && HomeData.amount("diamond") == diamondsBefore,
                "账本扣除对应资源，钻石保持原值");
        HomeData.saveNow();
        HomeData.loadFrom(com.watabou.utils.FileUtils.bundleFromFile("meta.dat").getBundle("garden_data"));
        check(HomeData.wood() == woodBefore - 75 && HomeData.stone() == stoneBefore - 50
                && HomeData.food() == foodBefore - 25, "防守扣款落盘后可以恢复");

        report.applyLocally();
        check(HomeData.wood() == woodBefore - 75 && HomeData.stone() == stoneBefore - 50
                && HomeData.food() == foodBefore - 25, "重放战报不重复扣款");

        HomeData.reset();
        wood.damaged = false;
        for (HomeBuilding building : HomeData.buildings()) {
            if (building.type == HomeBuilding.Type.CAMP) building.level = 2;
        }
        HomeData.buildings().add(wood);
        HomeData.gain("wood", HomeData.capacity("wood"));
        check(HomeData.wood() == HomeData.capacity("wood"), "三级仓库已装满");
        check(HomeData.demolitionOverflow(wood) == 325 && !HomeData.demolish(wood),
                "满仓 拆前 1000/1000、拆后上限 700、返还 25，需先消耗 325");
        HomeData.lose("wood", HomeData.demolitionOverflow(wood));
        check(HomeData.demolish(wood) && HomeData.wood() == 700 && HomeData.capacity("wood") == 700,
                "留出返还空间后即可拆仓");
        check(!HomeData.demolish(wood) && HomeData.wood() == 700, "重复拆除不能再次返还材料");
        check(HomeTroop.ARCHER.damageAgainstBuilding(100, HomeBuilding.Type.WOOD_STORAGE) == 80
                && HomeTroop.ARCHER.damageAgainstBuilding(100, HomeBuilding.Type.ARCHER_TOWER) == 65
                && HomeTroop.ARCHER.damageAgainstBuilding(100, HomeBuilding.Type.WALL) == 65
                && HomeTroop.SOLDIER.damageAgainstBuilding(100, HomeBuilding.Type.WALL) == 100,
                "弓箭手对普通建筑与防御建筑使用各自减伤，其他兵种不套用");
        check(standardFeesAreDiamondFree(), "每种建筑的建造、所有等级升级与维修均无需钻石");
        checkCampUpgradePayments();
        System.out.println("RaidDefenseCheck: " + checks + " checks passed");
    }

    private static void checkCampUpgradePayments() throws Exception {
        HomeData.reset();
        int[][] fees = {{1000, 500, 300}, {2000, 1000, 600}, {4000, 2000, 1200}, {8000, 4000, 2400}};
        String[] resources = {"wood", "stone", "food"};
        HomeBuilding.Type[] warehouses = {HomeBuilding.Type.WOOD_STORAGE, HomeBuilding.Type.STONE_STORAGE,
                HomeBuilding.Type.FOOD_STORAGE};
        int[] woodLimits = {3, 5, 11, 23};
        for (int tier = 0; tier < fees.length; tier++) {
            int startingLevel = tier + 1;
            HomeBuilding camp = HomeData.camp();
            check(Arrays.equals(HomeData.upgradeCost(camp), Arrays.copyOf(fees[tier], 5)),
                    "大本营 " + startingLevel + "→" + (startingLevel + 1) + " 的报价正确");
            HomeData.buildings().removeIf(HomeBuilding::storage);
            check(HomeData.storageLimit(warehouses[0]) == woodLimits[tier], "木仓数量允许凑齐本档费用");
            for (int i = 0; i < warehouses.length; i++) {
                HomeBuilding.Type type = warehouses[i];
                for (int index = 0; index < HomeData.storageLimit(type); index++) {
                    HomeBuilding warehouse = new HomeBuilding(type, index + 1, i * 3 + 2, type.w(), type.h());
                    warehouse.level = warehouse.effectiveMaxLevel(startingLevel);
                    HomeData.buildings().add(warehouse);
                }
                check(HomeData.capacity(resources[i]) >= fees[tier][i], "现有单仓加成可凑齐 " + resources[i]);
                HomeData.gain(resources[i], fees[tier][i] - HomeData.amount(resources[i]));
            }
            HomeData.lose("wood", 1);
            check(HomeData.upgrade(camp) == HomeData.UpgradeResult.NO_RESOURCE && camp.construction == null
                    && HomeData.wood() == fees[tier][0] - 1 && HomeData.stone() == fees[tier][1]
                    && HomeData.food() == fees[tier][2], "缺一木时三项材料全保留");
            HomeData.gain("wood", 1);
            check(HomeData.upgrade(camp) == HomeData.UpgradeResult.OK && camp.level == startingLevel
                    && HomeData.wood() == 0 && HomeData.stone() == 0 && HomeData.food() == 0,
                    "一次扣齐本档费用，施工期内保持原等级");
            long deadline = camp.construction.completesAt;
            check(deadline - camp.construction.startedAt == (startingLevel + 1) * 3_600_000L
                    && HomeData.upgrade(camp) == HomeData.UpgradeResult.UNDER_CONSTRUCTION,
                    "工期符合规定且拦截重复施工");
            HomeData.saveNow();
            HomeData.loadFrom(com.watabou.utils.FileUtils.bundleFromFile("meta.dat").getBundle("garden_data"));
            check(HomeData.camp().construction.completesAt == deadline
                    && !HomeData.finishConstructions(deadline - 1).any()
                    && HomeData.finishConstructions(deadline).any()
                    && HomeData.campLevel() == startingLevel + 1, "读档恢复后到点完工");
        }
        check(HomeData.upgrade(HomeData.camp()) == HomeData.UpgradeResult.MAX_LEVEL, "满级不再允许升级");
    }

    private static boolean standardFeesAreDiamondFree() {
        for (HomeBuilding.Type type : HomeBuilding.Type.values()) {
            int[] build = HomeData.buildCost(type);
            if (build != null && build[3] != 0) return false;
            HomeBuilding building = new HomeBuilding(type, 0, 0, type.w(), type.h());
            for (int level = 1; level <= building.maxLevel(); level++) {
                building.level = level;
                int[] upgrade = HomeData.upgradeCost(building);
                if (upgrade != null && upgrade[3] != 0) return false;
                if (HomeData.repairCost(building)[3] != 0) return false;
            }
        }
        return true;
    }
}
