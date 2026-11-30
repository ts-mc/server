package com.theysix.tsxmas;

import net.playavalon.mythicdungeons.api.MythicDungeonsService;
import net.playavalon.mythicdungeons.api.events.dungeon.PlayerFinishDungeonEvent;
import net.playavalon.mythicdungeons.api.events.dungeon.PlayerLeaveDungeonEvent;
import net.playavalon.mythicdungeons.api.events.dungeon.PlayerStartDungeonEvent;
import net.playavalon.mythicdungeons.api.events.party.MythicPartyJoinEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;

import java.time.Duration;

/** Tracks the configured MythicDungeons map without touching world or instance files. */
final class DungeonRuns implements Listener {
    private final TSXMASPlugin p;
    private static final String SCOPE="dungeon-cooldown";
    DungeonRuns(TSXMASPlugin p){this.p=p;}
    private String id(){return p.settings().config().getString("competition.mythicdungeons-id","");}
    private int maxParty(){return p.settings().config().getInt("competition.dungeon-max-party-size",8);}
    private long cooldownMillis(){return Duration.ofHours(p.settings().config().getLong("competition.dungeon-cooldown-hours",2)).toMillis();}
    private boolean matches(Object event){
        if(id().isBlank()||id().equals("CHANGE_ME"))return false;
        try {
            Object dungeon=event.getClass().getMethod("getDungeon").invoke(event);
            return dungeon!=null && id().equals(dungeon.getClass().getMethod("getWorldName").invoke(dungeon));
        }catch(ReflectiveOperationException e){p.getLogger().warning("Could not identify the MythicDungeons map: "+e.getClass().getSimpleName());return false;}
    }
    private long remaining(String uuid) throws Exception {
        long expiry=Long.parseLong(p.store().get(SCOPE,uuid,"until","0"));
        return Math.max(0,expiry-System.currentTimeMillis());
    }
    boolean active(Player player) throws Exception {return id().equals(p.store().get("dungeon-active",player.getUniqueId().toString(),"map",""));}
    String status(Player player) {
        try {
            long ms=remaining(player.getUniqueId().toString());
            if(ms>0)return "Cooldown: "+Math.max(1,Duration.ofMillis(ms).toMinutes())+" minutes remaining";
            if(active(player))return "In dungeon • wave "+(p.cup==null?0:p.cup.clearedWaves(player))+" / "+p.settings().config().getInt("competition.dungeon-max-waves",50);
            return id().equals("CHANGE_ME")?"Dungeon map pending • party controls are available":"Ready for a run • "+p.settings().config().getInt("competition.dungeon-max-waves",50)+" waves maximum";
        }catch(Exception e){return "Run status unavailable";}
    }
    void checkQueue(Player player,MythicDungeonsService service) throws Exception {
        var party=service.getParty(player);
        var members=party==null?java.util.List.of(player):party.getPlayers();
        if(members.size()>maxParty())throw new IllegalArgumentException("Dungeon parties can have at most "+maxParty()+" players.");
        for(Player member:members){
            long ms=remaining(member.getUniqueId().toString());
            if(ms>0)throw new IllegalArgumentException(member.getName()+" has "+Math.max(1,Duration.ofMillis(ms).toMinutes())+" minutes of dungeon cooldown left.");
        }
    }
    void checkInvite(Player player) {
        MythicDungeonsService service=Bukkit.getServicesManager().load(MythicDungeonsService.class);
        if(service==null)throw new IllegalArgumentException("The party system is unavailable.");
        var party=service.getParty(player);
        if(party!=null && party.getPlayers().size()>=maxParty())throw new IllegalArgumentException("Your party already has "+maxParty()+" players.");
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void partyJoin(MythicPartyJoinEvent event){
        if(event.getParty().getPlayers().size()>=maxParty()){
            event.setCancelled(true);
            Player player=event.getJoiningPlayer().getPlayer();
            if(player!=null)p.reply(player,"That party is full ("+maxParty()+" players).");
        }
    }
    @EventHandler public void start(PlayerStartDungeonEvent event){
        if(!matches(event))return;
        try{
            Player player=event.getPlayer();
            if(p.cup!=null)try{p.cup.requireDungeonOpen(player);}catch(IllegalArgumentException e){
                p.reply(player,e.getMessage());
                Bukkit.getScheduler().runTask(p,()->player.performCommand("md leave"));
                return;
            }
            if(remaining(player.getUniqueId().toString())>0){
                p.reply(player,"Your dungeon cooldown is still active.");
                Bukkit.getScheduler().runTask(p,()->player.performCommand("md leave"));
                return;
            }
            p.store().put("dungeon-active",player.getUniqueId().toString(),"map",id());
        }
        catch(Exception e){p.getLogger().warning("Could not record dungeon entry: "+e.getClass().getSimpleName());}
    }
    @EventHandler public void finish(PlayerFinishDungeonEvent event){
        if(!matches(event))return;
        Player player=event.getPlayer();String uuid=player.getUniqueId().toString();
        try{
            if(!active(player))return;
            Object instance=event.getClass().getMethod("getInstance").invoke(event);
            if(instance==null)throw new IllegalStateException("Dungeon completion has no instance ID");
            String run=String.valueOf(instance.getClass().getMethod("getUuid").invoke(instance));
            p.store().tx(()->{
                if(p.store().once("dungeon-wins",uuid,run)){
                    p.store().put(SCOPE,uuid,"until",System.currentTimeMillis()+cooldownMillis());
                    p.rewards().enqueue(uuid,"dungeon-win:"+run,p.settings().config().getString("competition.dungeon-win-reward","dungeon-win"));
                }
                return null;
            });
            p.reply(player,"Dungeon complete! Your reward is ready. You can enter again in "+p.settings().config().getLong("competition.dungeon-cooldown-hours",2)+" hours.");
        }catch(Exception e){p.getLogger().warning("Could not finish dungeon reward for "+uuid+": "+e.getClass().getSimpleName());}
    }
    @EventHandler(priority=EventPriority.LOWEST) public void death(PlayerDeathEvent event){
        Player player=event.getEntity();String uuid=player.getUniqueId().toString();
        try{
            if(!id().equals(p.store().get("dungeon-active",uuid,"map","")))return;
            if(remaining(uuid)==0){
                p.store().put(SCOPE,uuid,"until",System.currentTimeMillis()+cooldownMillis());
                p.reply(player,"Dungeon cooldown started: "+p.settings().config().getLong("competition.dungeon-cooldown-hours",2)+" hours after death.");
            }
        }catch(Exception e){p.getLogger().warning("Could not record dungeon death: "+e.getClass().getSimpleName());}
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void leave(PlayerLeaveDungeonEvent event){
        if(!matches(event))return;
        try{
            Player player=event.getPlayer();
            p.store().put("dungeon-active",player.getUniqueId().toString(),"map","");
            Bukkit.getScheduler().runTaskLater(p,()->{
                if(player.isOnline())try{p.rewards().deliver(player);}catch(Exception e){p.getLogger().warning("Dungeon reward delivery deferred: "+e.getClass().getSimpleName());}
            },2L);
        }
        catch(Exception e){p.getLogger().warning("Could not clear dungeon entry: "+e.getClass().getSimpleName());}
    }
    @EventHandler public void join(PlayerJoinEvent event){
        Player player=event.getPlayer();
        Bukkit.getScheduler().runTaskLater(p,()->{
            try{
                MythicDungeonsService service=Bukkit.getServicesManager().load(MythicDungeonsService.class);
                if(service!=null&&!service.isPlayerInDungeon(player))p.store().put("dungeon-active",player.getUniqueId().toString(),"map","");
            }catch(Exception e){p.getLogger().warning("Could not reconcile dungeon session: "+e.getClass().getSimpleName());}
        },20L);
    }
}
