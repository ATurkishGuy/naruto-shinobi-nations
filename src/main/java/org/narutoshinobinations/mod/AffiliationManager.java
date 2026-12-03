package org.narutoshinobinations.mod;

import java.util.Locale;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

/** Server-authoritative village and organization membership workflow. */
public final class AffiliationManager {
    public static final String AKATSUKI = "akatsuki";
    public static final int REJOIN_FOOD_COST = 256;
    public static final int REJOIN_RYO_COST = 256;

    private AffiliationManager() { }

    public static void openScreen(ServerPlayer player) {
        AffiliationWorldData data = AffiliationWorldData.get(player.serverLevel());
        java.util.List<ClientboundAffiliationDataPacket.GroupEntry> groups = data.groups().stream()
                .map(group -> new ClientboundAffiliationDataPacket.GroupEntry(group.id(), group.name(),
                        group.kind().key(), group.ownerName(), group.memberCount()))
                .toList();

        String currentType = "none";
        String currentKey = "";
        String currentName = "";
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        if (village != null) {
            currentType = "village";
            currentKey = village.key();
        } else if (!PlayerNinjaProgressData.organization(player).isEmpty()) {
            currentType = "organization";
            currentKey = PlayerNinjaProgressData.organization(player);
        } else {
            UUID groupId = PlayerNinjaProgressData.customGroup(player);
            AffiliationWorldData.Group group = data.group(groupId);
            if (group != null) {
                currentType = group.kind().key();
                currentKey = group.id().toString();
                currentName = group.name();
            } else if (groupId != null) {
                PlayerNinjaProgressData.setCustomGroup(player, null);
            }
        }

        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new ClientboundAffiliationDataPacket(currentType, currentKey, currentName,
                        PlayerNinjaProgressData.rank(player) == NinjaRank.KAGE, groups));
    }

    public static void leaveVillage(ServerPlayer player) {
        ShinobiVillage village = PlayerNinjaProgressData.village(player);
        if (village == null) {
            player.sendSystemMessage(ModText.text("message.affiliation.no_village"));
            return;
        }
        VillageStorageData.Context storageContext = VillageStorageData.context(player);
        VillageStorageData.get(player.serverLevel()).removeGrant(storageContext, player.getUUID());
        PlayerNinjaProgressData.hasSelectedVillageOnce(player);
        SquadManager.releaseAll(player);
        PlayerNinjaProgressData.setFormerVillage(player, village);
        PlayerNinjaProgressData.setTrespassVillage(player, null);
        PlayerNinjaProgressData.setSuppressedTrespassVillage(player, null);
        PlayerNinjaProgressData.clearVillage(player);
        player.sendSystemMessage(ModText.text("message.affiliation.left_village", village.displayComponent())
                .withStyle(ChatFormatting.RED));
    }

    public static void leaveNonVillageAffiliation(ServerPlayer player) {
        if (applyOrganizationLeave(player)) {
            PlayerSkillData.sync(player);
            player.sendSystemMessage(ModText.text("message.affiliation.left_organization"));
            openScreen(player);
            return;
        }
        UUID groupId = PlayerNinjaProgressData.customGroup(player);
        AffiliationWorldData data = AffiliationWorldData.get(player.serverLevel());
        AffiliationWorldData.Group group = data.group(groupId);
        if (group == null) {
            PlayerNinjaProgressData.setCustomGroup(player, null);
            openScreen(player);
            return;
        }
        if (group.isOwner(player.getUUID())) {
            if (group.memberCount() > 1) {
                player.sendSystemMessage(ModText.text("message.affiliation.owner_cannot_leave"));
                return;
            }
            VillageStorageData.get(player.serverLevel()).transferAndRemoveCustomGroup(
                    group.id(), player, player.serverLevel().getServer().overworld());
            data.removeGroup(group.id());
            VillageLandData.get(player.serverLevel()).remove(DiplomacyVillageRef.customKey(group.id()));
            if (group.kind() == AffiliationWorldData.GroupKind.VILLAGE) {
                DynamicVillageDiplomacyData.get(player.serverLevel()).removeVillage(
                        DiplomacyVillageRef.customKey(group.id()));
            }
        } else {
            data.removeMember(groupId, player.getUUID());
            VillageStorageData.get(player.serverLevel()).removeGrantForCustomGroup(
                    groupId, player.getUUID());
        }
        PlayerNinjaProgressData.setCustomGroup(player, null);
        PlayerSkillData.sync(player);
        player.sendSystemMessage(ModText.text("message.affiliation.left_custom", group.name()));
        openScreen(player);
    }

    static boolean applyOrganizationLeave(ServerPlayer player) {
        if (PlayerNinjaProgressData.organization(player).isEmpty()) return false;
        VillageStorageData.Context storageContext = VillageStorageData.context(player);
        VillageStorageData.get(player.serverLevel()).removeGrant(storageContext, player.getUUID());
        PlayerNinjaProgressData.setOrganization(player, "");
        return true;
    }

    public static void requestVillageJoin(ServerPlayer player, ShinobiVillage village) {
        if (village == null || rejectAlreadyAffiliated(player)) return;
        if (village == PlayerNinjaProgressData.formerVillage(player) && !canPayRejoinCost(player)) {
            player.sendSystemMessage(ModText.text("message.affiliation.rejoin_cost_missing",
                    REJOIN_FOOD_COST, REJOIN_RYO_COST));
            return;
        }

        UUID playerKage = VillageGovernanceData.get(player.serverLevel()).activePlayerKage(village);
        if (playerKage != null && !playerKage.equals(player.getUUID())) {
            submitRequest(player, playerKage, AffiliationWorldData.TargetKind.STANDARD_VILLAGE, village.key());
            return;
        }
        if (finalizeVillageJoin(player, village)) openScreen(player);
    }

    public static void joinAkatsuki(ServerPlayer player) {
        joinOrganization(player, BuiltInOrganization.AKATSUKI);
    }

    public static void joinOrganization(ServerPlayer player, BuiltInOrganization organization) {
        if (!applyOrganizationJoin(player, organization)) return;
        PlayerSkillData.sync(player);
        player.sendSystemMessage(ModText.text("message.affiliation.joined_" + organization.key())
                .withStyle(ChatFormatting.DARK_RED));
        openScreen(player);
    }

    static boolean applyOrganizationJoin(ServerPlayer player, BuiltInOrganization organization) {
        if (rejectAlreadyAffiliated(player)) return false;
        if (PlayerNinjaProgressData.rank(player).ordinal() < NinjaRank.HALF_KAGE.ordinal()) {
            player.sendSystemMessage(ModText.text("message.affiliation." + organization.key() + "_rank_required",
                    NinjaRank.HALF_KAGE.displayComponent()));
            return false;
        }
        PlayerNinjaProgressData.setOrganization(player, organization.key());
        PlayerNinjaProgressData.setCustomGroup(player, null);
        return true;
    }

    public static void requestCustomJoin(ServerPlayer player, UUID groupId) {
        if (rejectAlreadyAffiliated(player)) return;
        AffiliationWorldData.Group group = AffiliationWorldData.get(player.serverLevel()).group(groupId);
        if (group == null) {
            player.sendSystemMessage(ModText.text("message.affiliation.group_missing"));
            return;
        }
        submitRequest(player, group.owner(), AffiliationWorldData.TargetKind.CUSTOM_GROUP, group.id().toString());
    }

    public static void createGroup(ServerPlayer player, String requestedName, AffiliationWorldData.GroupKind kind) {
        if (rejectAlreadyAffiliated(player)) return;
        if (PlayerNinjaProgressData.rank(player) != NinjaRank.KAGE) {
            player.sendSystemMessage(ModText.text("message.affiliation.kage_required"));
            return;
        }
        String name = sanitizeName(requestedName);
        if (name.length() < 3) {
            player.sendSystemMessage(ModText.text("message.affiliation.invalid_name"));
            return;
        }
        AffiliationWorldData data = AffiliationWorldData.get(player.serverLevel());
        if (data.nameExists(name)) {
            player.sendSystemMessage(ModText.text("message.affiliation.name_taken"));
            return;
        }
        ShinobiVillage formerVillage = PlayerNinjaProgressData.formerVillage(player);
        AffiliationWorldData.Group group = data.createGroup(player.getUUID(),
                player.getGameProfile().getName(), name, kind);
        PlayerNinjaProgressData.setCustomGroup(player, group.id());
        PlayerNinjaProgressData.setOrganization(player, "");
        if (kind == AffiliationWorldData.GroupKind.VILLAGE && formerVillage != null) {
            DynamicVillageDiplomacyData.get(player.serverLevel()).setScore(
                    DiplomacyVillageRef.customKey(group.id()), formerVillage.key(), -50);
        }
        PlayerSkillData.sync(player);
        player.sendSystemMessage(ModText.text("message.affiliation.created", name).withStyle(ChatFormatting.GREEN));
        openScreen(player);
    }

    public static int reviewFromChat(ServerPlayer owner, String requestId, String decision) {
        UUID id;
        try {
            id = UUID.fromString(requestId);
        } catch (IllegalArgumentException ignored) {
            return 0;
        }
        boolean accept;
        if ("accept".equalsIgnoreCase(decision)) accept = true;
        else if ("reject".equalsIgnoreCase(decision)) accept = false;
        else return 0;

        AffiliationWorldData data = AffiliationWorldData.get(owner.serverLevel());
        AffiliationWorldData.JoinRequest request = data.request(id);
        if (request == null || !request.owner().equals(owner.getUUID())) {
            owner.sendSystemMessage(ModText.text("message.affiliation.request_expired"));
            return 0;
        }
        String targetName = requestTargetName(data, request);
        ModNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> owner),
                new ClientboundAffiliationConfirmationPacket(id, request.applicantName(), targetName, accept));
        return 1;
    }

    public static void applyRequestDecision(ServerPlayer owner, UUID requestId, boolean accept) {
        AffiliationWorldData data = AffiliationWorldData.get(owner.serverLevel());
        AffiliationWorldData.JoinRequest request = data.request(requestId);
        if (request == null || !request.owner().equals(owner.getUUID())) {
            owner.sendSystemMessage(ModText.text("message.affiliation.request_expired"));
            return;
        }
        MinecraftServer server = owner.getServer();
        ServerPlayer applicant = server == null ? null : server.getPlayerList().getPlayer(request.applicant());
        if (!accept) {
            data.removeRequest(requestId);
            owner.sendSystemMessage(ModText.text("message.affiliation.request_rejected", request.applicantName()));
            if (applicant != null) applicant.sendSystemMessage(ModText.text("message.affiliation.application_rejected",
                    requestTargetName(data, request)).withStyle(ChatFormatting.RED));
            return;
        }
        if (applicant == null) {
            owner.sendSystemMessage(ModText.text("message.affiliation.applicant_offline"));
            return;
        }
        if (PlayerNinjaProgressData.hasAnyAffiliation(applicant)) {
            data.removeRequest(requestId);
            owner.sendSystemMessage(ModText.text("message.affiliation.applicant_joined_elsewhere"));
            return;
        }

        boolean joined = switch (request.targetKind()) {
            case STANDARD_VILLAGE -> finalizeVillageJoin(applicant,
                    ShinobiVillage.fromKey(request.targetKey()));
            case CUSTOM_GROUP -> finalizeCustomJoin(applicant, parseUuid(request.targetKey()));
        };
        if (!joined) return;
        data.removeRequest(requestId);
        owner.sendSystemMessage(ModText.text("message.affiliation.request_accepted", applicant.getDisplayName())
                .withStyle(ChatFormatting.GREEN));
        applicant.sendSystemMessage(ModText.text("message.affiliation.application_accepted",
                requestTargetName(data, request)).withStyle(ChatFormatting.GREEN));
        openScreen(applicant);
    }

    public static void notifyPendingRequests(ServerPlayer owner) {
        AffiliationWorldData data = AffiliationWorldData.get(owner.serverLevel());
        for (AffiliationWorldData.JoinRequest request : data.requestsForOwner(owner.getUUID())) {
            sendRequestMessage(owner, request, requestTargetName(data, request));
        }
    }

    public static boolean isAkatsukiMember(ServerPlayer player) {
        return organizationOf(player) == BuiltInOrganization.AKATSUKI;
    }

    public static BuiltInOrganization organizationOf(ServerPlayer player) {
        return BuiltInOrganization.fromKey(PlayerNinjaProgressData.organization(player));
    }

    public static boolean isOrganizationMember(ServerPlayer player, NarutoNpcVariant variant) {
        BuiltInOrganization organization = organizationOf(player);
        return organization != null && organization.contains(variant);
    }

    private static void submitRequest(ServerPlayer applicant, UUID owner,
                                      AffiliationWorldData.TargetKind targetKind, String targetKey) {
        AffiliationWorldData data = AffiliationWorldData.get(applicant.serverLevel());
        AffiliationWorldData.JoinRequest request = data.createRequest(applicant.getUUID(),
                applicant.getGameProfile().getName(), owner, targetKind, targetKey);
        ServerPlayer ownerPlayer = applicant.getServer() == null ? null
                : applicant.getServer().getPlayerList().getPlayer(owner);
        String targetName = requestTargetName(data, request);
        if (ownerPlayer != null) sendRequestMessage(ownerPlayer, request, targetName);
        applicant.sendSystemMessage(ModText.text("message.affiliation.application_sent", targetName)
                .withStyle(ChatFormatting.GOLD));
        openScreen(applicant);
    }

    private static void sendRequestMessage(ServerPlayer owner, AffiliationWorldData.JoinRequest request,
                                           String targetName) {
        owner.sendSystemMessage(ModText.text("message.affiliation.request_received",
                request.applicantName(), targetName).withStyle(ChatFormatting.GOLD));
        String base = "/nsn_affiliation_response " + request.id() + " ";
        MutableComponent accept = ModText.text("message.affiliation.accept")
                .withStyle(style -> style.withColor(ChatFormatting.GREEN).withUnderlined(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, base + "accept"))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                ModText.text("message.affiliation.review_hover"))));
        MutableComponent reject = ModText.text("message.affiliation.reject")
                .withStyle(style -> style.withColor(ChatFormatting.RED).withUnderlined(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, base + "reject")));
        owner.sendSystemMessage(Component.empty().append(accept).append(Component.literal("  ")).append(reject));
    }

    private static boolean finalizeVillageJoin(ServerPlayer player, ShinobiVillage village) {
        if (village == null || PlayerNinjaProgressData.hasAnyAffiliation(player)) return false;
        ShinobiVillage former = PlayerNinjaProgressData.formerVillage(player);
        if (former == village && !consumeRejoinCost(player)) {
            player.sendSystemMessage(ModText.text("message.affiliation.rejoin_cost_missing",
                    REJOIN_FOOD_COST, REJOIN_RYO_COST));
            return false;
        }
        NinjaRank rank = PlayerNinjaProgressData.rank(player);
        if (former != null && former != village) {
            int penalty = rank == NinjaRank.KAGE ? 15 : rank == NinjaRank.HALF_KAGE ? 10 : 5;
            VillageDiplomacyData.get(player.serverLevel()).addScore(former, village, -penalty);
            player.sendSystemMessage(ModText.text("message.affiliation.relation_penalty",
                    former.displayComponent(), village.displayComponent(), penalty));
        }
        PlayerNinjaProgressData.setOrganization(player, "");
        PlayerNinjaProgressData.setCustomGroup(player, null);
        PlayerNinjaProgressData.setTrespassVillage(player, null);
        PlayerNinjaProgressData.setSuppressedTrespassVillage(player, null);
        PlayerNinjaProgressData.setVillage(player, village);
        if (former == village) PlayerNinjaProgressData.setFormerVillage(player, null);
        player.sendSystemMessage(ModText.text("message.affiliation.joined_village", village.displayComponent())
                .withStyle(ChatFormatting.GREEN));
        return true;
    }

    private static boolean finalizeCustomJoin(ServerPlayer player, UUID groupId) {
        if (groupId == null || PlayerNinjaProgressData.hasAnyAffiliation(player)) return false;
        AffiliationWorldData data = AffiliationWorldData.get(player.serverLevel());
        AffiliationWorldData.Group group = data.group(groupId);
        if (group == null) {
            player.sendSystemMessage(ModText.text("message.affiliation.group_missing"));
            return false;
        }
        data.addMember(groupId, player.getUUID());
        PlayerNinjaProgressData.setCustomGroup(player, groupId);
        PlayerNinjaProgressData.setOrganization(player, "");
        PlayerSkillData.sync(player);
        return true;
    }

    private static boolean rejectAlreadyAffiliated(ServerPlayer player) {
        if (!PlayerNinjaProgressData.hasAnyAffiliation(player)) return false;
        player.sendSystemMessage(ModText.text("message.affiliation.leave_first"));
        return true;
    }

    private static boolean canPayRejoinCost(ServerPlayer player) {
        return countRyo(player) >= REJOIN_RYO_COST && countFood(player) >= REJOIN_FOOD_COST;
    }

    private static boolean consumeRejoinCost(ServerPlayer player) {
        if (!canPayRejoinCost(player)) return false;
        consumeMatching(player, REJOIN_RYO_COST, stack -> stack.is(ModItems.RYO.get()));
        consumeMatching(player, REJOIN_FOOD_COST, ItemStack::isEdible);
        player.getInventory().setChanged();
        return true;
    }

    private static int countRyo(ServerPlayer player) {
        return countMatching(player, stack -> stack.is(ModItems.RYO.get()));
    }

    private static int countFood(ServerPlayer player) {
        return countMatching(player, ItemStack::isEdible);
    }

    private static int countMatching(ServerPlayer player, java.util.function.Predicate<ItemStack> predicate) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (predicate.test(stack)) count += stack.getCount();
        }
        return count;
    }

    private static void consumeMatching(ServerPlayer player, int amount,
                                        java.util.function.Predicate<ItemStack> predicate) {
        int remaining = amount;
        for (int slot = 0; slot < player.getInventory().getContainerSize() && remaining > 0; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!predicate.test(stack)) continue;
            int taken = Math.min(remaining, stack.getCount());
            stack.shrink(taken);
            remaining -= taken;
        }
    }

    private static String sanitizeName(String raw) {
        if (raw == null) return "";
        String cleaned = raw.replace("§", "").replaceAll("[\\p{Cntrl}]", "")
                .trim().replaceAll("\\s+", " ");
        return cleaned.substring(0, Math.min(24, cleaned.length()));
    }

    private static String requestTargetName(AffiliationWorldData data,
                                            AffiliationWorldData.JoinRequest request) {
        if (request.targetKind() == AffiliationWorldData.TargetKind.STANDARD_VILLAGE) {
            ShinobiVillage village = ShinobiVillage.fromKey(request.targetKey());
            return village == null ? request.targetKey() : village.displayComponent().getString();
        }
        AffiliationWorldData.Group group = data.group(parseUuid(request.targetKey()));
        return group == null ? request.targetKey() : group.name();
    }

    private static UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
