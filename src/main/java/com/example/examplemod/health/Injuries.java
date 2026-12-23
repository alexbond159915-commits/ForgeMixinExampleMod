package com.example.examplemod.health;

import com.example.examplemod.ExampleMod;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import static com.example.examplemod.health.Condition.*;

@Mod.EventBusSubscriber(modid=ExampleMod.MODID)
public final class Injuries {
    private static final String KEY=ExampleMod.MODID+":condition_v1";
    private static final DamageSource STRAIN=new DamageSource("examplemod.strain").setDamageBypassesArmor();

    private Injuries() {}

    static Condition read(EntityPlayer player) {
        return Condition.read(player.getEntityData().getIntArray(KEY));
    }

    static void save(EntityPlayer player,Condition c) {
        NBTTagCompound data=player.getEntityData();
        if (c.active()) data.setIntArray(KEY,c.save());
        else data.removeTag(KEY);
    }

    @SubscribeEvent public static void clonePlayer(PlayerEvent.Clone event) {
        if (event.isWasDeath()) event.getEntityPlayer().getEntityData().removeTag(KEY);
        else save(event.getEntityPlayer(),read(event.getOriginal()));
    }

    private static boolean affected(EntityPlayer p) {
        return !p.world.isRemote && p.isEntityAlive() && !p.isCreative() && !p.isSpectator() && !(p instanceof FakePlayer);
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void hurt(LivingDamageEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer) || !(event.getAmount()>0)) return;
        EntityPlayer player=(EntityPlayer)event.getEntityLiving();
        DamageSource source=event.getSource();
        if (!affected(player) || source==STRAIN || source==DamageSource.OUT_OF_WORLD
                || source==DamageSource.STARVE || source==DamageSource.WITHER || source.isMagicDamage()) return;
        Condition c=read(player);
        int hit=Math.max(2,Math.min(90,Math.round(event.getAmount()*5)));
        int side=player.getRNG().nextInt(2);
        int site;
        boolean wound=false;
        if (source==DamageSource.FALL) {
            site=LEFT_LEG+side;
            c.hit(LEFT_LEG+1-side,hit/2,false);
        } else if (source==DamageSource.DROWN || source==DamageSource.IN_WALL) {
            site=LUNGS;
        } else if (source==DamageSource.ANVIL || source==DamageSource.FALLING_BLOCK || source==DamageSource.FLY_INTO_WALL) {
            site=HEAD;
        } else if (source.isExplosion()) {
            site=CHEST;
            c.hit(LEFT_ARM+side,hit/2,true);
            c.hit(LEFT_LEG+1-side,hit/2,true);
            wound=true;
        } else if (source.isFireDamage()) {
            site=source==DamageSource.HOT_FLOOR?LEFT_LEG+side:player.getRNG().nextInt(LUNGS);
        } else if (source.isProjectile() && source.getImmediateSource()!=null) {
            Entity shot=source.getImmediateSource();
            double h=(shot.posY-player.posY)/player.height;
            site=h>.83?HEAD:h>.6?CHEST:h>.4?BELLY:LEFT_LEG+side;
            wound=true;
        } else {
            // Vanilla melee has no contact point. Use a weighted distribution instead.
            int roll=player.getRNG().nextInt(10);
            site=roll==0?HEAD:roll<=3?CHEST:roll<=5?BELLY:roll<=8?LEFT_ARM+side:LEFT_LEG+side;
            wound=source==DamageSource.CACTUS || source.getTrueSource()!=null;
        }
        c.trauma(site,hit,wound,side);
        save(player,c);
        if (hit>=8) message(player,c.bleeding()?"bleeding":"hurt",new TextComponentTranslation("care.site."+site));
    }

    // One short pulse per latched fault. No gas items, blocks or damage through solid walls.
    public static void vent(World world,BlockPos pos,boolean dense) {
        if (!(world instanceof WorldServer)) return;
        Vec3d center=new Vec3d(pos).add(0.5,0.5,0.5);
        ((WorldServer)world).spawnParticle(dense?EnumParticleTypes.SMOKE_LARGE:EnumParticleTypes.CLOUD,
                center.x,center.y+0.6,center.z,22,.55,.3,.55,.035);
        for (EntityPlayer player:world.getEntitiesWithinAABB(EntityPlayer.class,new AxisAlignedBB(pos).grow(4))) {
            if (!affected(player) || player.getDistanceSq(center.x,center.y,center.z)>16) continue;
            RayTraceResult ray=world.rayTraceBlocks(player.getPositionEyes(1),center);
            if (ray!=null && !pos.equals(ray.getBlockPos())) continue;
            ItemStack mask=player.getItemStackFromSlot(EntityEquipmentSlot.HEAD);
            if (mask.getItem() instanceof PlantMask) {
                mask.damageItem(1,player);
                message(player,"filtered");
                continue;
            }
            Condition c=read(player);
            c.expose(dense);
            save(player,c);
            message(player,dense?"echo":"mist");
        }
    }

    static void message(EntityPlayer player,String key,Object... values) {
        player.sendStatusMessage(new TextComponentTranslation("care."+key,values),true);
    }

    // Expiring effects do not remove or shorten buffs from other mods or potions.
    private static void effect(EntityPlayer p,Potion effect) {
        PotionEffect old=p.getActivePotionEffect(effect);
        if (old==null || (old.getAmplifier()==0 && old.getDuration()<25))
            p.addPotionEffect(new PotionEffect(effect,35,0,true,false));
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        EntityPlayer p=event.player;
        if (event.phase!=TickEvent.Phase.END || p.ticksExisted%20!=0 || !affected(p)) return;
        boolean poisoned=p.isPotionActive(MobEffects.POISON);
        if (!poisoned && !p.getEntityData().hasKey(KEY)) return;
        Condition c=read(p);
        boolean rest=p.isPlayerSleeping() || (p.onGround && !p.isSprinting() && p.getFoodStats().getFoodLevel()>=16
                && p.distanceWalkedModified==p.prevDistanceWalkedModified);
        boolean strain=c.advance(rest,poisoned);
        boolean overdose=c.load>=OVERDOSE;
        boolean leg=c.damage[LEFT_LEG]+c.damage[RIGHT_LEG]>=25 || ((c.flags(LEFT_LEG)|c.flags(RIGHT_LEG))&BROKEN)!=0;
        if (leg || c.loss>=35 || c.damage[HEART]>=10 || overdose) effect(p,MobEffects.SLOWNESS);
        if (c.damage[HEAD]>=20 || c.toxin>=25 || c.worstInfection()>=25 || overdose) effect(p,MobEffects.WEAKNESS);
        // Use a synced effect for mining so the client renders matching break progress.
        boolean brokenArm=((c.flags(LEFT_ARM)|c.flags(RIGHT_ARM))&BROKEN)!=0;
        if (brokenArm || c.damage[LEFT_ARM]+c.damage[RIGHT_ARM]>=10) effect(p,MobEffects.MINING_FATIGUE);
        if (brokenArm) effect(p,MobEffects.WEAKNESS);
        if (c.damage[LUNGS]>=8 || c.damage[HEART]>=10) p.setSprinting(false);
        if (c.damage[STOMACH]>=10) p.addExhaustion(0.25F);
        if (c.boost>0 && !overdose) effect(p,MobEffects.HASTE);
        save(p,c);
        if (strain && p.getHealth()>1) p.attackEntityFrom(STRAIN,Math.min(1F,p.getHealth()-1));
        if (p.ticksExisted%100==0) {
            if (overdose) message(p,"overdose");
            else if (c.bleeding()) message(p,"bleedAlert");
            else if (c.toxin>=25) message(p,"poisoned");
            else if (c.worstInfection()>0) message(p,"infection");
        }
    }
}
