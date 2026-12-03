package org.narutoshinobinations.mod;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.projectile.Projectile;

public final class VillageAffiliation {
    private VillageAffiliation() {
    }

    public static ShinobiVillage of(NarutoNpcVariant variant) {
        return switch (variant.faction()) {
            case LEAF -> ShinobiVillage.LEAF;
            case SAND -> ShinobiVillage.SAND;
            case MIST -> ShinobiVillage.MIST;
            case CLOUD -> ShinobiVillage.CLOUD;
            case STONE -> ShinobiVillage.STONE;
            default -> null;
        };
    }

    public static ShinobiVillage of(Entity entity) {
        if (entity instanceof ServerPlayer player) return PlayerNinjaProgressData.village(player);
        if (entity instanceof NarutoNpcEntity npc) return of(npc.getVariant());
        if (entity instanceof Projectile projectile && projectile.getOwner() != null) return of(projectile.getOwner());
        if (entity instanceof TamableAnimal tame && tame.getOwner() != null) return of(tame.getOwner());
        return null;
    }

    /** A player who declared war on the villages and one of their shinobi. */
    private static boolean atWar(Entity a, Entity b) {
        return a instanceof ServerPlayer player && PlayerNinjaProgressData.declaredWar(player) && b instanceof NarutoNpcEntity npc && of(npc.getVariant()) != null;
    }

    /** The Union's Kage and a shinobi of one of the five villages. */
    private static boolean unionAllies(Entity a, Entity b) {
        return a instanceof ServerPlayer player && VillageUnion.leads(player) && b instanceof NarutoNpcEntity npc && of(npc.getVariant()) != null;
    }

    public static boolean areProtectedAllies(ServerLevel level, Entity first, Entity second) {
        Entity resolvedFirst = affiliationOwner(first);
        Entity resolvedSecond = affiliationOwner(second);
        for (Entity e : new Entity[]{resolvedFirst, resolvedSecond}) {   // an add-on's story foe is nobody's protected ally
            if (e instanceof NarutoNpcEntity npc && npc.getPersistentData().getBoolean("NsnStoryFoe")) return false;
        }
        if (unionAllies(resolvedFirst, resolvedSecond) || unionAllies(resolvedSecond, resolvedFirst)) return true;   // before old grudges
        if (atWar(resolvedFirst, resolvedSecond) || atWar(resolvedSecond, resolvedFirst)) return false;
        if (resolvedFirst instanceof ServerPlayer player && resolvedSecond instanceof NarutoNpcEntity npc
                && VillageBoundaryManager.isFormerVillageEnemy(player, of(npc.getVariant()))) return false;
        if (resolvedSecond instanceof ServerPlayer player && resolvedFirst instanceof NarutoNpcEntity npc
                && VillageBoundaryManager.isFormerVillageEnemy(player, of(npc.getVariant()))) return false;
        if (areOrganizationAllies(resolvedFirst, resolvedSecond)) return true;
        if (unionAllies(resolvedFirst, resolvedSecond) || unionAllies(resolvedSecond, resolvedFirst)) return true;
        String a = diplomacyKey(resolvedFirst);
        String b = diplomacyKey(resolvedSecond);
        if (a == null || b == null) return false;
        if (a.equals(b)) return true;
        ShinobiVillage standardA = ShinobiVillage.fromKey(a);
        ShinobiVillage standardB = ShinobiVillage.fromKey(b);
        return standardA != null && standardB != null
                ? VillageDiplomacyData.get(level).relation(standardA, standardB) == VillageRelation.ALLIANCE
                : DynamicVillageDiplomacyData.get(level).relation(a, b) == VillageRelation.ALLIANCE;
    }

    public static boolean areAtWar(ServerLevel level, Entity first, Entity second) {
        String a = diplomacyKey(affiliationOwner(first));
        String b = diplomacyKey(affiliationOwner(second));
        if (a == null || b == null || a.equals(b)) return false;
        ShinobiVillage standardA = ShinobiVillage.fromKey(a);
        ShinobiVillage standardB = ShinobiVillage.fromKey(b);
        return standardA != null && standardB != null
                ? VillageDiplomacyData.get(level).relation(standardA, standardB) == VillageRelation.WAR
                : DynamicVillageDiplomacyData.get(level).relation(a, b) == VillageRelation.WAR;
    }

    public static boolean isEnemy(ServerLevel level, Entity first, Entity second) {
        if (second instanceof NarutoNpcEntity npc && npc.getVariant().faction() == NarutoNpcVariant.Faction.ROGUE) {
            return true;
        }
        return areAtWar(level, first, second);
    }

    private static boolean areOrganizationAllies(Entity first, Entity second) {
        if (first instanceof ServerPlayer player) {
            if (second instanceof ServerPlayer other) {
                BuiltInOrganization organization = AffiliationManager.organizationOf(player);
                return organization != null && organization == AffiliationManager.organizationOf(other);
            }
            return second instanceof NarutoNpcEntity npc && AffiliationManager.isOrganizationMember(player, npc.getVariant());
        }
        if (second instanceof ServerPlayer player && first instanceof NarutoNpcEntity npc) {
            return AffiliationManager.isOrganizationMember(player, npc.getVariant());
        }
        return first instanceof NarutoNpcEntity npc && second instanceof NarutoNpcEntity other
                && BuiltInOrganization.shareRoster(npc.getVariant(), other.getVariant());
    }

    private static Entity affiliationOwner(Entity entity) {
        if (entity instanceof Projectile projectile && projectile.getOwner() != null) return projectile.getOwner();
        if (entity instanceof TamableAnimal tame && tame.getOwner() != null) return tame.getOwner();
        return entity;
    }

    static String diplomacyKey(Entity entity) {
        if (entity instanceof ServerPlayer player) {
            ShinobiVillage village = PlayerNinjaProgressData.village(player);
            if (village != null) return village.key();
            java.util.UUID groupId = PlayerNinjaProgressData.customGroup(player);
            AffiliationWorldData.Group group = AffiliationWorldData.get(player.serverLevel()).group(groupId);
            return group != null && group.kind() == AffiliationWorldData.GroupKind.VILLAGE
                    ? DiplomacyVillageRef.customKey(group.id()) : null;
        }
        if (entity instanceof NarutoNpcEntity npc) {
            ShinobiVillage village = of(npc.getVariant());
            return village == null ? null : village.key();
        }
        return null;
    }

    public static Entity responsibleEntity(Entity direct, Entity causing) {
        if (causing != null) return causing;
        if (direct instanceof Projectile projectile && projectile.getOwner() != null) return projectile.getOwner();
        if (direct instanceof TamableAnimal tame && tame.getOwner() != null) return tame.getOwner();
        return direct;
    }
}
