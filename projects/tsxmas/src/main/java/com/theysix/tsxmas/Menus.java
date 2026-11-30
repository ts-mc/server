package com.theysix.tsxmas;

import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.playavalon.mythicdungeons.api.MythicDungeonsService;
import java.util.*;

public final class Menus implements Listener {
    private final TSXMASPlugin p;
    public Menus(TSXMASPlugin p) {this.p=p;}
    private static final class View implements InventoryHolder {
        Inventory inventory;
        final Map<Integer,String> actions=new HashMap<>();
        public Inventory getInventory() {return inventory;}
    }
    private View view(String title,int size) {
        View v=new View();v.inventory=Bukkit.createInventory(v,size,Component.text(title,NamedTextColor.DARK_AQUA));return v;
    }
    private void button(View v,int slot,Material material,String title,List<String> lore,String action,int amount) {
        ItemStack item=new ItemStack(material,Math.min(64,Math.max(1,amount)));var meta=item.getItemMeta();
        meta.displayName(Component.text(title,NamedTextColor.AQUA));meta.lore(lore.stream().map(s->Component.text(s,NamedTextColor.GRAY)).toList());item.setItemMeta(meta);
        v.inventory.setItem(slot,item);if(action!=null)v.actions.put(slot,action);
    }
    void cupMenu(Player player){
        View v=view("Christmas • 15 Discord role places",36);
        button(v,2,Material.SPRUCE_SAPLING,"Winter hub",List.of("Explore from December 1"),"hub",1);
        button(v,4,Material.CHEST,"Advent calendar",List.of("One active hour each day"),"calendar",1);
        button(v,6,Material.RED_SHULKER_BOX,"Present hunt",List.of("Enter from December 24","Your timer starts on entry"),"hunt",1);
        button(v,13,Material.IRON_SWORD,"Ice dungeon party",List.of("Gather up to 8 players","Manage your party and run"),"dungeon party-menu",1);
        Material[] icons={Material.CHEST,Material.BLUE_ICE,Material.PAPER,Material.CLOCK,Material.GOLDEN_HELMET};
        for(int i=0;i<ChristmasCup.TRACKS.size();i++){
            String track=ChristmasCup.TRACKS.get(i);
            button(v,20+i,icons[i],track.toUpperCase(Locale.ROOT),List.of(ChristmasCup.PLACES.get(i)+" role places","View standings"),"top "+track,1);
        }
        player.openInventory(v.inventory);
    }
    void dungeonParty(Player player) {
        View v=view("Xmas Dungeon • Party & Run",54);
        MythicDungeonsService service=Bukkit.getServicesManager().load(MythicDungeonsService.class);
        var party=service==null?null:service.getParty(player);
        int maxParty=p.settings().config().getInt("competition.dungeon-max-party-size",8);
        String status=party==null?"No party yet":party.getPlayers().size()+" / "+maxParty+" players • Leader: "+party.getLeader().getName();
        button(v,4,Material.IRON_SWORD,"Party status",List.of(status),"dungeon party",1);
        if(party!=null) {
            int slot=10;
            for(Player member:party.getPlayers()) {
                if(slot>17)break;
                button(v,slot++,Material.PLAYER_HEAD,member.getName(),List.of(member.getUniqueId().equals(party.getLeader().getUniqueId())?"Leader":"Member","Click to manage"),"dungeon member-menu "+member.getName(),1);
            }
        }
        button(v,19,Material.EMERALD,"Create party",List.of("Start a party before inviting players"),"dungeon party-create",1);
        button(v,20,Material.NAME_TAG,"Invite player",List.of("Choose an online player"),"dungeon invite-menu",1);
        button(v,21,Material.WRITABLE_BOOK,"Accept invite",List.of("Join the most recent invitation"),"dungeon party-join",1);
        button(v,22,Material.IRON_DOOR,"Leave party",List.of("Leave your current party"),"dungeon party-leave",1);
        button(v,23,Material.BARRIER,"Disband party",List.of("Leader only • removes all members"),"dungeon party-disband",1);
        button(v,29,Material.DIAMOND_SWORD,"Queue for dungeon",List.of("Requires a configured dungeon map","All party members must be off cooldown"),"dungeon queue",1);
        button(v,30,Material.LIME_DYE,"Ready up",List.of("Confirm the dungeon queue"),"dungeon ready",1);
        button(v,31,Material.RED_DYE,"Cancel ready check",List.of("Withdraw from the queue"),"dungeon notready",1);
        button(v,32,Material.OAK_DOOR,"Leave dungeon",List.of("Exit your current dungeon run"),"dungeon leave",1);
        button(v,40,Material.CLOCK,"Run status",List.of(p.dungeonRuns()==null?"Dungeon integration unavailable":p.dungeonRuns().status(player)),null,1);
        button(v,49,Material.ARROW,"Back to Xmas menu",List.of(),"menu",1);
        player.openInventory(v.inventory);
    }
    void dungeonMember(Player player,String name) {
        Player target=Bukkit.getPlayerExact(name);
        if(target==null) {p.reply(player,"That player is no longer online.");dungeonParty(player);return;}
        View v=view("Party • "+name,27);
        button(v,11,Material.GOLDEN_HELMET,"Make leader",List.of("Transfer party leadership"),"dungeon party-lead "+name,1);
        button(v,15,Material.BARRIER,"Remove from party",List.of("Leader only"),"dungeon party-kick "+name,1);
        button(v,22,Material.ARROW,"Back to party",List.of(),"dungeon party-menu",1);
        player.openInventory(v.inventory);
    }
    void dungeonInvites(Player player) {
        View v=view("Invite a player",54);int slot=0;
        for(Player target:Bukkit.getOnlinePlayers()) {
            if(target.getUniqueId().equals(player.getUniqueId()))continue;
            if(slot>=45)break;
            button(v,slot,Material.PLAYER_HEAD,target.getName(),List.of("Click to invite to your party"),"dungeon party-invite "+target.getName(),1);slot++;
        }
        if(slot==0)button(v,22,Material.PAPER,"No other players online",List.of("Invite players when they join"),null,1);
        button(v,49,Material.ARROW,"Back to party",List.of(),"dungeon party-menu",1);player.openInventory(v.inventory);
    }
    void cupWinners(Player pl) throws Exception {
        if(!pl.hasPermission("tsxmas.staff"))throw new IllegalArgumentException(p.text("no-permission"));
        View v=view("Xmas role winners",54);int slot=0;
        for(var winner:p.cup.winners()){
            String discord=p.cup.discordId(winner.uuid());
            String detail=discord==null||discord.isBlank()?"Discord account not linked":"Discord ID: "+discord;
            button(v,slot++,Material.PLAYER_HEAD,winner.track()+" #"+winner.place()+" · "+p.playerName(winner.uuid()),List.of("Minecraft UUID: "+winner.uuid(),detail,"Score: "+winner.score()),null,1);
        }
        if(slot==0)button(v,22,Material.PAPER,"No qualifying winners yet",List.of(),null,1);
        pl.openInventory(v.inventory);
    }
    void cupCalendar(Player pl) throws Exception {
        View v=view("December • daily active play",45);
        String id=pl.getUniqueId().toString();
        var days=p.store().markedKeys("cup-days",id);
        var today=java.time.LocalDate.now(p.settings().zone);
        for(int day=1;day<=25;day++){
            var date=java.time.LocalDate.of(p.settings().year,12,day);
            boolean done=days.contains(date.toString());
            String info=done?"Completed":date.equals(today)?p.store().get("cup-play",id,date.toString(),"0")+" / 3600 seconds":date.isBefore(today)?"Missed":"Upcoming";
            button(v,8+day,done?Material.LIME_DYE:Material.CLOCK,"December "+day,List.of(info),null,day);
        }
        button(v,40,Material.ARROW,"Christmas hub menu",List.of(),"menu",1);pl.openInventory(v.inventory);
    }
    void cupBoard(Player pl,String track) throws Exception {
        var rows=p.cup.ranking(track,28);View v=view("Christmas • "+track,54);
        int i=0;
        for(var row:rows){
            var lore=new ArrayList<String>();
            lore.add(row.get("score")+" "+switch(track){case "hunt"->"presents";case "dungeon"->"waves";case "votes"->"votes";case "advent"->"days / 25";default->"hill seconds";});
            if(track.equals("hunt")||track.equals("dungeon")){
                long ms=Long.parseLong(row.get("elapsed"));
                lore.add(String.format(Locale.ROOT,"%d:%02d.%03d elapsed",ms/60000,ms/1000%60,ms%1000));
            }
            button(v,10+(i/7)*9+i%7,Material.PAPER,"#"+(i+1)+" "+p.playerName(row.get("owner")),lore,null,1);i++;
        }
        if(i==0)button(v,22,Material.PAPER,"No scores yet",List.of(),null,1);
        button(v,49,Material.ARROW,"All standings",List.of(),"menu",1);pl.openInventory(v.inventory);
    }
    public void main(Player player) {
        View v=view(p.text("menu-title"),27);
        String[] names={"calendar","hunt","delivery","build","secret","raffle","market"};
        Material[] icons={Material.CHEST,Material.SWEET_BERRIES,Material.MINECART,Material.SNOW_BLOCK,Material.WRITABLE_BOOK,Material.PAPER,Material.EMERALD};
        for(int i=0;i<names.length;i++)button(v,10+i,icons[i],p.text("menu-"+names[i]),List.of(p.text("menu-open")),names[i],1);
        button(v,22,Material.BOOK,p.text("menu-leaderboards"),List.of(p.text("menu-open")),"top",1);
        button(v,24,Material.CARVED_PUMPKIN,p.text("menu-grinch"),List.of(p.text("grinch-info")),"grinch",1);
        player.openInventory(v.inventory);
    }
    public void activity(Player player,String event) throws Exception {activity(player,event,1);}
    public void activity(Player player,String event,int page) throws Exception {
        View v=view(p.text("menu-"+event),54);
        button(v,4,Material.CLOCK,p.events().state(event),List.of(p.text("activity-state-info")),null,1);
        if(event.equals("delivery"))button(v,2,Material.CHEST,p.text("delivery-start-button"),List.of(p.text("delivery-start-hint")),"delivery start",1);
        List<String> ids=event.equals("delivery")?p.settings().events().getStringList("delivery.stops"):new ArrayList<>(p.settings().events().getConfigurationSection("hunt.objectives").getKeys(false));
        int pages=Math.max(1,(ids.size()+27)/28);
        if(page<1 || page>pages)throw new IllegalArgumentException("Choose a page between 1 and "+pages);
        int offset=(page-1)*28;
        var completed=p.store().markedKeys(event,player.getUniqueId().toString());
        for(int index=offset;index<Math.min(ids.size(),offset+28);index++) {
            String id=ids.get(index);int position=index-offset;int slot=10+(position/7)*9+position%7;
            String point=event.equals("delivery")?id:p.settings().events().getString("hunt.objectives."+id+".location");
            var loc=p.settings().point(point);
            boolean done=completed.contains(id);
            button(v,slot,done?Material.LIME_DYE:Material.CHEST,id,List.of(done?p.text("activity-complete"):p.text("activity-visit"),event.equals("delivery")?"X: "+loc.getBlockX()+" Y: "+loc.getBlockY()+" Z: "+loc.getBlockZ():p.text("hunt-search-hint")),done?null:event+(event.equals("delivery")?" deliver ":" find ")+id,1);
        }
        if(page>1)button(v,45,Material.ARROW,p.text("activity-previous"),List.of(),event+" menu "+(page-1),1);
        if(page<pages)button(v,53,Material.ARROW,p.text("activity-next"),List.of(),event+" menu "+(page+1),1);
        button(v,49,Material.ARROW,p.text("leaderboard-back"),List.of(),"menu",1);player.openInventory(v.inventory);
    }
    public void leaderboardSelect(Player player) {
        View v=view(p.text("leaderboards-title"),27);int i=0;
        for(String event:Events.NAMES) {
            int slot=i<7?10+i:22;i++;
            button(v,slot,Material.BOOK,p.leaderboardTitle(event),List.of(p.leaderboardMetric(event)),"top "+event,1);
        }
        button(v,26,Material.ARROW,p.text("leaderboard-back"),List.of(),"menu",1);player.openInventory(v.inventory);
    }
    public void leaderboard(Player player,String event) throws Exception {
        var board=p.leaderboards().board(event);View v=view(p.text("leaderboard-heading").replace("{event}",p.leaderboardTitle(event)),54);
        if(board.hidden()||board.entries().isEmpty())button(v,22,Material.PAPER,p.text(board.hidden()?"leaderboard-private":"leaderboard-empty"),List.of(p.leaderboardMetric(event)),null,1);
        else for(int i=0;i<board.entries().size();i++) {
            var entry=board.entries().get(i);int slot=10+(i/7)*9+i%7;
            Material icon=entry.rank()==1?Material.GOLD_INGOT:entry.rank()==2?Material.IRON_INGOT:entry.rank()==3?Material.COPPER_INGOT:Material.PAPER;
            String title=p.text("leaderboard-entry-title").replace("{rank}",String.valueOf(entry.rank())).replace("{player}",p.playerName(entry.uuid()));
            button(v,slot,icon,title,List.of(p.text("leaderboard-score").replace("{score}",String.valueOf(entry.score())),p.leaderboardMetric(event)),null,1);
        }
        button(v,49,Material.ARROW,p.text("leaderboard-back"),List.of(p.text("leaderboard-refresh").replace("{seconds}",String.valueOf(p.settings().config().getInt("leaderboards.refresh-seconds",10)))),"top",1);player.openInventory(v.inventory);
    }
    public void calendar(Player player,boolean preview) throws Exception {
        if(preview && !player.hasPermission("tsxmas.staff")) throw new IllegalArgumentException(p.text("no-permission"));
        View v=view(p.text("calendar-title")+(preview?" (Preview)":""),45);
        String owner=player.getUniqueId().toString();
        var claimed=p.store().markedKeys("calendar",owner);
        var unlocked=p.store().markedKeys("unlock",owner);
        var now=java.time.Instant.now();
        for(int day=1;day<=25;day++) {
            String key="day-"+day;
            var state=AdventClock.state(now,p.settings().zone,p.settings().year,day,claimed.contains(key),p.settings().config().getString("calendar.missed-days"),unlocked.contains(key));
            Material icon=switch(state) {case CLAIMED->Material.LIME_STAINED_GLASS_PANE;case AVAILABLE->Material.CHEST;case MISSED->Material.GRAY_STAINED_GLASS_PANE;default->Material.RED_STAINED_GLASS_PANE;};
            button(v,day+8,icon,"December "+day,List.of(p.text("calendar-"+state.name().toLowerCase(Locale.ROOT)),"Reward: "+p.settings().config().getString("calendar.days."+day)),!preview && state==AdventClock.Day.AVAILABLE?"calendar claim "+day:null,day);
        }
        button(v,40,Material.ARROW,p.text("leaderboard-back"),List.of(),"menu",1);
        player.openInventory(v.inventory);
    }
    public void market(Player player) throws Exception {
        View v=view(p.text("market-title"),54);int slot=0;
        var items=p.settings().events().getConfigurationSection("market.items");
        for(String id:items.getKeys(false)) {
            if(slot>=54) break;
            String path="market.items."+id;
            button(v,slot++,Material.matchMaterial(p.settings().events().getString(path+".icon","CHEST")),p.settings().events().getString(path+".name",id),List.of("Price: "+p.settings().events().getLong(path+".price")+" "+p.settings().events().getString(path+".currency"),"Stock: "+p.events().stock(id)),"market buy "+id,1);
        }player.openInventory(v.inventory);
    }
    @EventHandler(priority=EventPriority.HIGHEST)
    public void click(InventoryClickEvent event) {
        if(!(event.getView().getTopInventory().getHolder() instanceof View v))return;
        event.setCancelled(true);
        if(!(event.getWhoClicked() instanceof Player player) || event.getRawSlot()<0 || event.getRawSlot()>=v.inventory.getSize())return;
        String action=v.actions.get(event.getRawSlot());
        if(action!=null) Bukkit.getScheduler().runTask(p,()->{
            if(!player.isOnline() || player.getOpenInventory().getTopInventory().getHolder()!=v)return;
            if(action.equals("dungeon invite-menu")) {dungeonInvites(player);return;}
            if(action.equals("dungeon party-menu")) {dungeonParty(player);return;}
            if(action.startsWith("dungeon member-menu ")) {dungeonMember(player,action.substring("dungeon member-menu ".length()));return;}
            player.closeInventory();p.commands().execute(player,false,action.split(" "));});
    }
    @EventHandler public void drag(InventoryDragEvent event) {if(event.getView().getTopInventory().getHolder() instanceof View)event.setCancelled(true);}
}
