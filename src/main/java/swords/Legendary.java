package swords;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.*;
import org.bukkit.util.Vector;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import java.util.*;

public final class Legendary extends JavaPlugin implements Listener {
 enum Sword {
  CREEPER("Creeper",ChatColor.GREEN,new String[]{"Creeper Blast","TNT Barrage","Nuclear Strike"},new int[]{10,25,90},"ABA CDC AEA",new Material[]{Material.TNT,Material.NETHERITE_BLOCK,Material.CREEPER_HEAD,Material.NETHERITE_SWORD,Material.NETHER_STAR}),
  GOD("God",ChatColor.GOLD,new String[]{"Divine Teleport","Heavenly Ray","Divine Protection"},new int[]{15,25,90},"ABA CDC EFE",new Material[]{Material.GOLD_BLOCK,Material.NETHER_STAR,Material.TOTEM_OF_UNDYING,Material.NETHERITE_SWORD,Material.DIAMOND_BLOCK,Material.BEACON}),
  ZOMBIE("Zombie",ChatColor.DARK_GREEN,new String[]{"Undead Army","Plague","Warden Awakening"},new int[]{30,35,120},"ABA CDC EFE",new Material[]{Material.ZOMBIE_HEAD,Material.NETHERITE_BLOCK,Material.ECHO_SHARD,Material.NETHERITE_SWORD,Material.ROTTEN_FLESH,Material.NETHER_STAR}),
  DEVIL("Devil",ChatColor.RED,new String[]{"Hellstrike","Hellfire","Satan's Judgment"},new int[]{15,30,90},"ABA CDC EFE",new Material[]{Material.WITHER_SKELETON_SKULL,Material.NETHERITE_BLOCK,Material.BLAZE_ROD,Material.NETHERITE_SWORD,Material.MAGMA_BLOCK,Material.NETHER_STAR});
  final String label,pattern; final ChatColor color; final String[] powers; final int[] seconds; final Material[] ingredients;
  Sword(String l,ChatColor c,String[] p,int[] s,String pat,Material[] i){label=l;color=c;powers=p;seconds=s;pattern=pat;ingredients=i;}
  String id(){return name().toLowerCase(Locale.ROOT);}
 }
 final Map<UUID,long[][]> cooldown=new HashMap<>();
 final Map<UUID,Long> clicks=new HashMap<>();
 final Set<Inventory> menus=Collections.newSetFromMap(new WeakHashMap<>());
 NamespacedKey key(Sword s){return new NamespacedKey("legendary_swords",s.id());}
 ItemStack item(Sword s){ItemStack i=new ItemStack(Material.NETHERITE_SWORD);ItemMeta m=i.getItemMeta();m.setItemModel(key(s));m.setDisplayName(s.color+s.label+" Sword");List<String> lore=new ArrayList<>();String[] input={"Right-click","Shift + right-click","F"};for(int n=0;n<3;n++)lore.add(ChatColor.GRAY+input[n]+": "+s.powers[n]+" ("+s.seconds[n]+"s)");m.setLore(lore);i.setItemMeta(m);return i;}
 Sword kind(ItemStack i){if(i==null||i.getType()!=Material.NETHERITE_SWORD||!i.hasItemMeta())return null;for(Sword s:Sword.values())if(key(s).equals(i.getItemMeta().getItemModel()))return s;return null;}
 Sword recipe(Recipe r){if(r instanceof Keyed k)for(Sword s:Sword.values())if(key(s).equals(k.getKey()))return s;return null;}
 boolean crafted(Sword s){return getConfig().getBoolean("crafted."+s.id());}
 void register(Sword s){Bukkit.removeRecipe(key(s));if(crafted(s))return;ShapedRecipe r=new ShapedRecipe(key(s),item(s));r.shape(s.pattern.split(" "));for(int n=0;n<s.ingredients.length;n++)r.setIngredient((char)('A'+n),s.ingredients[n]);Bukkit.addRecipe(r);}
 @Override public void onEnable(){for(Sword s:Sword.values())register(s);getServer().getPluginManager().registerEvents(this,this);SwordResourcePack.enable(this);}
 @Override public void onDisable(){saveConfig();for(Sword s:Sword.values())Bukkit.removeRecipe(key(s));}
 @EventHandler public void prepare(PrepareItemCraftEvent e){Sword s=recipe(e.getRecipe());if(s!=null&&(crafted(s)||Arrays.stream(e.getInventory().getMatrix()).anyMatch(i->kind(i)!=null)))e.getInventory().setResult(null);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void craft(CraftItemEvent e){Sword s=recipe(e.getRecipe());if(s==null)return;if(crafted(s)||e.isShiftClick()||e.getClick()!=ClickType.LEFT||Arrays.stream(e.getInventory().getMatrix()).anyMatch(i->kind(i)!=null)){e.setCancelled(true);e.getWhoClicked().sendMessage("Use a normal left click; each sword can be crafted only once.");return;}getConfig().set("crafted."+s.id(),true);saveConfig();Bukkit.getScheduler().runTask(this,()->Bukkit.removeRecipe(key(s)));}
 @EventHandler public void menuClick(InventoryClickEvent e){if(menus.contains(e.getView().getTopInventory())){e.setCancelled(true);if(e.getView().getTopInventory().getSize()==27&&e.getRawSlot()>=0&&e.getRawSlot()<27&&e.getWhoClicked() instanceof Player p){Sword s=kind(e.getCurrentItem());if(s!=null)Bukkit.getScheduler().runTask(this,()->p.performCommand("recipe "+s.id()));}}}
 @EventHandler public void menuDrag(InventoryDragEvent e){if(menus.contains(e.getView().getTopInventory()))e.setCancelled(true);}
 @EventHandler public void interact(PlayerInteractEvent e){if(e.getHand()!=EquipmentSlot.HAND)return;if(e.getAction()!=org.bukkit.event.block.Action.RIGHT_CLICK_AIR&&e.getAction()!=org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK)return;Sword s=kind(e.getPlayer().getInventory().getItemInMainHand());if(s==null)return;e.setCancelled(true);Player p=e.getPlayer();long now=System.currentTimeMillis();if(now-clicks.getOrDefault(p.getUniqueId(),0L)<150)return;clicks.put(p.getUniqueId(),now);cast(p,s,p.isSneaking()?1:0);}
 @EventHandler public void swap(PlayerSwapHandItemsEvent e){Sword s=kind(e.getPlayer().getInventory().getItemInMainHand());if(s!=null){e.setCancelled(true);cast(e.getPlayer(),s,2);}}
 void cmd(Player p,String command){Bukkit.dispatchCommand(Bukkit.getConsoleSender(),"execute as "+p.getUniqueId()+" at @s run "+command);}
 void effect(Player p,PotionEffectType t,int seconds,int amplifier){p.addPotionEffect(new PotionEffect(t,seconds*20,amplifier,false,false));}
 void cast(Player p,Sword s,int n){long[] cd=cooldown.computeIfAbsent(p.getUniqueId(),k->new long[4][3])[s.ordinal()];long now=System.currentTimeMillis();if(cd[n]>now){p.sendActionBar(Component.text("Cooldown: "+((cd[n]-now+999)/1000)+"s"));return;}cd[n]=now+s.seconds[n]*1000L;p.sendActionBar(Component.text(s.powers[n]));Location l=p.getLocation();World w=p.getWorld();switch(s){
 case CREEPER -> {if(n==0){effect(p,PotionEffectType.RESISTANCE,1,4);cmd(p,"summon minecraft:creeper ~ ~ ~ {Fuse:0s,ignited:1b,ExplosionRadius:6b,Silent:1b}");}else if(n==1){for(int j=0;j<8;j++){double a=j*Math.PI/4;TNTPrimed t=w.spawn(l.clone().add(Math.cos(a)*.7,1,Math.sin(a)*.7),TNTPrimed.class);t.setFuseTicks(20);t.setVelocity(new Vector(Math.cos(a)*.3,.12,Math.sin(a)*.3));}}else{effect(p,PotionEffectType.RESISTANCE,5,4);for(int f:new int[]{1,20,40}){TNTPrimed t=w.spawn(l,TNTPrimed.class);t.setFuseTicks(f);}}}
 case GOD -> {if(n==0){Player nearest=null;double d=900;for(Player q:w.getPlayers())if(q!=p&&q.getGameMode()!=GameMode.SPECTATOR&&q.getLocation().distanceSquared(l)<=d){nearest=q;d=q.getLocation().distanceSquared(l);}if(nearest==null){p.sendMessage("No other player nearby");break;}Location dest=nearest.getLocation();dest.setPitch(0);dest.subtract(dest.getDirection().multiply(2));if(dest.getBlock().isPassable()&&dest.clone().add(0,1,0).getBlock().isPassable())p.teleport(dest);else p.sendMessage("Teleport blocked");}else if(n==1){Location x=p.getEyeLocation();Vector v=x.getDirection().multiply(.5);outer:for(int j=0;j<100;j++){x.add(v);if(!x.getBlock().isPassable())break;w.spawnParticle(Particle.END_ROD,x,1,0,0,0,0);for(Entity ent:w.getNearbyEntities(x,.25,.25,.25))if(ent instanceof LivingEntity&&ent!=p){cmd(p,"damage "+ent.getUniqueId()+" 8 minecraft:sonic_boom by @s");break outer;}}}else{effect(p,PotionEffectType.RESISTANCE,8,2);effect(p,PotionEffectType.SPEED,8,1);effect(p,PotionEffectType.ABSORPTION,8,1);}}
 case ZOMBIE -> {if(n==0){for(int[] a:new int[][]{{2,0},{-2,0},{0,2}})minion(w.spawn(l.clone().add(a[0],0,a[1]),Zombie.class));}else if(n==1){for(Entity ent:w.getNearbyEntities(l,8,8,8))if(ent instanceof LivingEntity q&&q!=p&&q.getLocation().distanceSquared(l)<=64){q.addPotionEffect(new PotionEffect(PotionEffectType.POISON,120,0));q.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,120,1));}}else{Warden ward=w.spawn(l.clone().add(2,0,0),Warden.class);minion(ward);Bukkit.dispatchCommand(Bukkit.getConsoleSender(),"data merge entity "+ward.getUniqueId()+" {Brain:{memories:{\"minecraft:dig_cooldown\":{value:{},ttl:1200L}}}}");}}
 case DEVIL -> {if(n==0){Block b=p.getTargetBlockExact(50);if(b!=null)for(int j=0;j<5;j++)w.strikeLightning(b.getLocation());}else if(n==1){for(Entity ent:w.getNearbyEntities(l,6,6,6))if(ent instanceof LivingEntity&&ent!=p&&ent.getLocation().distanceSquared(l)<=36){cmd(p,"damage "+ent.getUniqueId()+" 6 minecraft:in_fire");if(ent instanceof Player)cmd(p,"damage "+ent.getUniqueId()+" 2 minecraft:on_fire");else ent.setFireTicks(100);}w.spawnParticle(Particle.FLAME,l.clone().add(0,1,0),100,3,1,3,.05);}else{effect(p,PotionEffectType.FIRE_RESISTANCE,5,0);for(int j=0;j<8;j++){double a=j*Math.PI/4;w.strikeLightning(l.clone().add(5*Math.cos(a),0,5*Math.sin(a)));}}}
 }}
 void minion(Mob m){m.setPersistent(true);m.setRemoveWhenFarAway(false);Bukkit.getScheduler().runTaskLater(this,()->{if(m.isValid())m.setHealth(0);},600);}
 @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){switch(command.getName()){
 case "discord" -> {sender.sendMessage(Component.text("SERVER DISCORD",NamedTextColor.BLUE));sender.sendMessage(Component.text("Click here to join!",NamedTextColor.AQUA).clickEvent(ClickEvent.openUrl("https://discord.gg/QFMNHHQsKP")));return true;}
 case "rules" -> {sender.sendMessage(ChatColor.GOLD+"MINECRAFT RULES");for(String line:new String[]{"1. No Elytra Mace. (1 Day Ban, 7 Day Ban, Permanent Ban)","2. No naked killing. (Kick, 1 Day Ban, Permanent Ban)","3. No cheating. (Instant Ban)","4. No scamming.","5. No forbidden items (Netherite, etc.).","6. NO NAKED KILLING!","7. Maximum 2 players per team."})sender.sendMessage(ChatColor.YELLOW+line);return true;}
 case "swordreset" -> {if(!sender.isOp())return true;for(Sword s:Sword.values())if(args.length==0||args[0].equalsIgnoreCase(s.id())){getConfig().set("crafted."+s.id(),false);register(s);}saveConfig();sender.sendMessage("Crafting limits reset.");return true;}
 case "recipe" -> {if(!(sender instanceof Player p))return true;if(args.length==0){Inventory inv=Bukkit.createInventory(null,27,"Legendary Sword Recipes");menus.add(inv);int j=10;for(Sword s:Sword.values()){ItemStack i=item(s);ItemMeta m=i.getItemMeta();m.setLore(List.of("Use /recipe "+s.id(),crafted(s)?"Already crafted":"Available"));i.setItemMeta(m);inv.setItem(j++,i);}p.openInventory(inv);return true;}for(Sword s:Sword.values())if(s.id().equalsIgnoreCase(args[0])){Inventory inv=Bukkit.createInventory(null,45,s.label+" Sword Recipe");menus.add(inv);String[] rows=s.pattern.split(" ");for(int r=0;r<3;r++)for(int c=0;c<3;c++)inv.setItem(10+r*9+c,new ItemStack(s.ingredients[rows[r].charAt(c)-'A']));inv.setItem(24,item(s));p.openInventory(inv);return true;}return true;}
 default -> {return false;}}}
}
