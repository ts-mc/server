package com.theysix.tsxmas;

import java.time.*;
import java.util.*;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;

/** December competition. Scores belong to a season and an authenticated Minecraft UUID. */
final class ChristmasCup implements Listener {
    static final List<String> TRACKS=List.of("hunt","dungeon","votes","advent","koth");
    static final List<Integer> PLACES=List.of(5,3,3,3,1);
    final TSXMASPlugin p;
    final Store db;
    private final Map<UUID,Location> positions=new HashMap<>();
    private final Map<UUID,Long> active=new HashMap<>();
    private final Map<UUID,Long> runs=new HashMap<>();
    private final Map<UUID,Integer> runWaves=new HashMap<>();
    int clearedWaves(Player player){return runWaves.getOrDefault(player.getUniqueId(),0);}
    private record Snapshot(long expires,List<Map<String,String>> rows){}
    private final Map<String,Snapshot> snapshots=new HashMap<>();
    ChristmasCup(TSXMASPlugin p) throws Exception {
        this.p=p;db=p.store();
        db.exec("CREATE TABLE IF NOT EXISTS cup_scores(season TEXT,track TEXT,owner TEXT,score INTEGER,elapsed INTEGER,achieved INTEGER,PRIMARY KEY(season,track,owner))");
        db.exec("CREATE INDEX IF NOT EXISTS cup_order ON cup_scores(season,track,score DESC,elapsed,achieved,owner)");
    }
    private LocalDate date(){return LocalDate.now(p.settings().zone);}
    private boolean open(int day){var d=date();return d.getYear()==p.settings().year && d.getMonthValue()==12 && d.getDayOfMonth()>=day && d.getDayOfMonth()<=25;}
    private void requireOpen(int day){if(!open(day))throw new IllegalArgumentException("Open December "+day+"–25 ("+p.settings().zone+")");}
    void requireDungeonOpen(Player player){if(!player.isOp())requireOpen(1);}
    private String world(String name){return p.settings().config().getString("competition."+name+"-world","");}
    private Location spawn(String name){
        World w=Bukkit.getWorld(world(name));
        if(w==null)throw new IllegalArgumentException("Staff must prepare the "+name+" world first.");
        return w.getSpawnLocation();
    }
    private void score(String track,String owner,long points,long elapsed) throws Exception {
        db.exec("INSERT INTO cup_scores VALUES(?,?,?,?,?,?) ON CONFLICT(season,track,owner) DO UPDATE SET score=excluded.score,elapsed=excluded.elapsed,achieved=excluded.achieved WHERE excluded.score>score OR (excluded.score=score AND excluded.elapsed<elapsed)",db.season,track,owner,points,elapsed,System.currentTimeMillis());
    }
    List<Map<String,String>> ranking(String track,int limit) throws Exception {
        if(!TRACKS.contains(track))throw new IllegalArgumentException("Choose "+String.join(", ",TRACKS));
        String key=track+"-"+limit;
        var cached=snapshots.get(key);long now=System.nanoTime();
        if(cached!=null && now<cached.expires())return cached.rows();
        var rows=db.query("SELECT owner,score,elapsed FROM cup_scores WHERE season=? AND track=? ORDER BY score DESC,elapsed,achieved,owner LIMIT ?",db.season,track,limit);
        snapshots.put(key,new Snapshot(now+5_000_000_000L,rows));return rows;
    }
    record Winner(String track,String uuid,int place,long score,long elapsed) {}
    List<Winner> winners() throws Exception {
        Set<String> selected=new HashSet<>();List<Winner> result=new ArrayList<>();
        for(int i=0;i<TRACKS.size();i++){
            String track=TRACKS.get(i);int place=0;
            for(var row:ranking(track,30)){
                if(track.equals("advent")&&!row.get("score").equals("25"))break;
                String uuid=row.get("owner");if(!selected.add(uuid))continue;
                result.add(new Winner(track,uuid,++place,Long.parseLong(row.get("score")),Long.parseLong(row.get("elapsed"))));
                if(place==PLACES.get(i))break;
            }
        }
        return result;
    }
    String discordId(String uuid) {
        if(!p.integrations().has("DiscordSRV"))return null;
        try {
            Object manager=Class.forName("github.scarsz.discordsrv.DiscordSRV").getMethod("getAccountLinkManager").invoke(null);
            return (String)manager.getClass().getMethod("getDiscordId",UUID.class).invoke(manager,UUID.fromString(uuid));
        }catch(ReflectiveOperationException e){return null;}
    }
    void enterDungeonTest(Player player) {
        if(!player.hasPermission("tsxmas.staff"))throw new IllegalArgumentException(p.text("no-permission"));
        if(!p.integrations().has("AdvancedDungeonArena"))throw new IllegalArgumentException("AdvancedDungeonArena is not loaded.");
        if(Bukkit.getWorld(world("dungeon"))==null)throw new IllegalArgumentException("The dungeon world is not loaded yet.");
        if(!player.performCommand("ada join ice_dungeon"))throw new IllegalArgumentException("Could not enter the ice dungeon.");
    }
    void enter(Player player,String name) throws Exception {
        if(!name.equals("hub")&&!player.isOp())requireOpen(name.equals("hunt")?24:1);
        if(name.equals("hunt")&&!player.isOp()&&p.settings().config().getStringList("competition.presents").isEmpty())throw new IllegalArgumentException("The present hunt still needs its markers.");
        if(name.equals("dungeon")){
            if(!player.performCommand("ada join ice_dungeon"))throw new IllegalArgumentException("The ice arena is unavailable.");
            return;
        }
        Location target=spawn(name);
        if(!player.teleport(target))throw new IllegalArgumentException("Travel was cancelled.");
    }
    private void startHunt(Player player) throws Exception {
        String id=player.getUniqueId().toString();
        if(db.get("cup-clock",id,"hunt","").isEmpty())db.put("cup-clock",id,"hunt",System.currentTimeMillis());
    }
    @EventHandler(ignoreCancelled=true) public void travel(PlayerTeleportEvent e){
        if(e.getPlayer().isOp())return;
        String target=e.getTo().getWorld().getName();
        if(target.equals(world("hunt"))&&!open(24))e.setCancelled(true);
    }
    @EventHandler public void loginPosition(org.spigotmc.event.player.PlayerSpawnLocationEvent e){
        if(e.getPlayer().isOp())return;
        String target=e.getSpawnLocation().getWorld().getName();
        if(target.equals(world("hunt"))&&!open(24)){
            e.setSpawnLocation(Bukkit.getWorld(world("hub"))!=null?spawn("hub"):Bukkit.getWorlds().getFirst().getSpawnLocation());
        }
    }
    @EventHandler public void login(PlayerJoinEvent e){
        Player pl=e.getPlayer();
        if(open(24)&&pl.getWorld().getName().equals(world("hunt")))p.tryPlayer(pl,()->startHunt(pl));
    }
    @EventHandler public void arrival(PlayerChangedWorldEvent e){
        Player pl=e.getPlayer();if(open(24)&&pl.getWorld().getName().equals(world("hunt")))p.tryPlayer(pl,()->startHunt(pl));
        runs.remove(pl.getUniqueId());
    }
    @EventHandler public void quit(PlayerQuitEvent e){UUID id=e.getPlayer().getUniqueId();positions.remove(id);active.remove(id);runs.remove(id);}
    @EventHandler(ignoreCancelled=false) public void present(PlayerInteractEvent e){
        Player pl=e.getPlayer();
        if(e.getHand()!=EquipmentSlot.HAND||e.getAction()!=org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK||e.getClickedBlock()==null||!open(24)||!pl.getWorld().getName().equals(world("hunt")))return;
        var b=e.getClickedBlock();String key=b.getX()+","+b.getY()+","+b.getZ();
        if(!p.settings().config().getStringList("competition.presents").contains(key))return;
        e.setCancelled(true);
        p.tryPlayer(pl,()->{
            String id=pl.getUniqueId().toString();
            db.tx(()->{
                startHunt(pl);
                if(!db.once("cup-presents",id,key))throw new IllegalArgumentException("Already found this present.");
                long elapsed=System.currentTimeMillis()-Long.parseLong(db.get("cup-clock",id,"hunt","0"));
                score("hunt",id,db.markedKeys("cup-presents",id).size(),Math.max(0,elapsed));return null;
            });p.reply(pl,"Present found!");
        });
    }
    void tick() throws Exception {
        if(!open(1))return;
        var day=date();List<Player> hill=new ArrayList<>();
        var c=p.settings().config();
        db.tx(()->{
            for(Player pl:Bukkit.getOnlinePlayers()){
                UUID id=pl.getUniqueId();Location l=pl.getLocation(),old=positions.put(id,l);
                long now=System.nanoTime();
                if(pl.isDead()||pl.getGameMode()==GameMode.SPECTATOR)continue;
                if(l.getWorld().getName().equals(world("hub")) && c.isList("competition.hill")){
                    var xyz=c.getIntegerList("competition.hill");
                    if(xyz.size()==3 && Math.abs(l.getY()-xyz.get(1))<=2 && Math.pow(l.getX()-xyz.get(0),2)+Math.pow(l.getZ()-xyz.get(2),2)<=16)hill.add(pl);
                }
                if(old==null)continue;
                if(old.getWorld()!=l.getWorld()||old.distanceSquared(l)>0.01||old.getYaw()!=l.getYaw())active.put(id,now);
                if(now-active.getOrDefault(id,now-120_000_000_000L)>60_000_000_000L)continue;
                String owner=id.toString(),key=day.toString();
                if(db.get("cup-days",owner,key,"").isEmpty()){
                    int seconds=Math.min(3600,Integer.parseInt(db.get("cup-play",owner,key,"0"))+10);
                    db.put("cup-play",owner,key,seconds);
                    if(seconds==3600 && db.once("cup-days",owner,key)){
                        score("advent",owner,db.markedKeys("cup-days",owner).size(),0);
                        p.rewards().enqueue(owner,"cup-advent:"+key,c.getString("calendar.days."+day.getDayOfMonth()));
                    }
                }

            }
            if(hill.size()==1){
                String owner=hill.getFirst().getUniqueId().toString();
                db.exec("INSERT INTO cup_scores VALUES(?,'koth',?,10,0,?) ON CONFLICT(season,track,owner) DO UPDATE SET score=score+10,achieved=excluded.achieved",db.season,owner,System.currentTimeMillis());
            }
            return null;
        });
    }
    void wave(CommandSender sender,String[] args) throws Exception {
        if(!(sender instanceof ConsoleCommandSender)||args.length!=3)throw new IllegalArgumentException("Console: tsxmas wave <online player> <start|cleared-wave>");
        Player pl=Bukkit.getPlayerExact(args[1]);
        if(pl==null)throw new IllegalArgumentException("Player must be online.");
        if(!pl.isOp())requireOpen(1);
        boolean inConfiguredRun=p.settings().config().getString("competition.mythicdungeons-id","").equals(db.get("dungeon-active",pl.getUniqueId().toString(),"map",""));
        if(!inConfiguredRun&&!pl.getWorld().getName().equals(world("dungeon")))throw new IllegalArgumentException("Player must be in the ice dungeon.");
        UUID id=pl.getUniqueId();
        if(args[2].equals("start")){runs.put(id,System.nanoTime());runWaves.put(id,0);}
        else {
            int wave=Integer.parseInt(args[2]);Long started=runs.get(id);
            int maxWave=p.settings().config().getInt("competition.dungeon-max-waves",50);
            if(wave<1||wave>maxWave||started==null||pl.isDead()||wave!=runWaves.getOrDefault(id,0)+1)throw new IllegalArgumentException("No active run or invalid next wave (1–"+maxWave+").");
            score("dungeon",id.toString(),wave,(System.nanoTime()-started)/1_000_000);
            runWaves.put(id,wave);
        }
    }
    @EventHandler public void death(org.bukkit.event.entity.PlayerDeathEvent e){runs.remove(e.getEntity().getUniqueId());runWaves.remove(e.getEntity().getUniqueId());}
    void hookVotes() throws Exception {
        var manager=Bukkit.getPluginManager();var provider=manager.getPlugin("VotifierPlus");
        if(provider==null){p.getLogger().warning("Christmas vote scoring needs VotifierPlus");return;}
        var type=provider.getClass().getClassLoader().loadClass("com.vexsoftware.votifier.model.VotifierEvent").asSubclass(Event.class);
        var getter=type.getMethod("getVote");var voteType=getter.getReturnType();
        var username=voteType.getMethod("getUsername");var service=voteType.getMethod("getServiceName");var timestamp=voteType.getMethod("getTimeStamp");
        manager.registerEvent(type,this,EventPriority.MONITOR,(listener,event)->{
            try {
                Object record=getter.invoke(event);
                String name=(String)username.invoke(record),site=(String)service.invoke(record),time=(String)timestamp.invoke(record);
                Bukkit.getScheduler().runTask(p,()->{
                    try{vote(name,site,time);}catch(Exception failure){p.getLogger().warning("Unable to credit Christmas vote: "+failure.getClass().getSimpleName());}
                });
            }catch(ReflectiveOperationException failure){throw new EventException(failure);}
        },p,true);
    }
    void vote(String name,String site,String timestamp) throws Exception {
        if(!open(1))return;
        var cached=Bukkit.getOfflinePlayerIfCached(name);
        String owner=cached==null?p.resolvePlayer(name):cached.getUniqueId().toString();
        db.tx(()->{
            if(db.once("cup-vote",owner,site+"|"+timestamp))score("votes",owner,db.markedKeys("cup-vote",owner).size(),0);
            return null;
        });
    }
}
