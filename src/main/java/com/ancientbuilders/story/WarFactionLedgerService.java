package com.ancientbuilders.story;

import com.ancientbuilders.simulation.BuilderIdentity;
import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Persistent abstract army/economy ledger. It never claims unloaded troops physically marched. */
public final class WarFactionLedgerService {
    private static final String RECORD = "war_faction";

    private WarFactionLedgerService() {}

    public static void initialize(LivingSocietyData data, long worldSeed, long worldDay) {
        for (WarFactionCatalog.Faction faction : WarFactionCatalog.all()) {
            if (data.contains(RECORD, faction.id())) continue;
            CompoundTag record = new CompoundTag();
            record.putString("id", faction.id());
            record.putString("name", faction.name());
            record.putString("headquartersType", faction.headquartersType());
            record.putInt("food", faction.startingFood());
            record.putInt("iron", faction.startingIron());
            record.putInt("coin", faction.startingCoin());
            record.putLong("lastSimulatedDay", worldDay);
            ListTag divisions = new ListTag();
            for (WarFactionCatalog.Division division : faction.divisions()) {
                CompoundTag entry = new CompoundTag();
                entry.putString("id", division.id());
                entry.putString("name", division.name());
                entry.putString("troopType", division.troopType());
                entry.putInt("troops", division.startingTroops());
                entry.putInt("morale", division.startingMorale());
                entry.putInt("dailyFoodDemand", division.dailyFoodDemand());
                divisions.add(entry);
            }
            record.put("divisions", divisions);
            ListTag generals = new ListTag();
            for (int index = 0; index < faction.generals().size(); index++) {
                WarFactionCatalog.GeneralSlot slot = faction.generals().get(index);
                CompoundTag entry = new CompoundTag();
                entry.putString("id", slot.id());
                UUID nameId = UUID.nameUUIDFromBytes((worldSeed + ":" + faction.id() + ":" + slot.id())
                        .getBytes(StandardCharsets.UTF_8));
                entry.putString("name", BuilderIdentity.generatedName(nameId) + " " + (index + 1));
                entry.putString("role", slot.role());
                entry.putInt("divisionIndex", slot.divisionIndex());
                entry.putString("temperament", slot.temperament());
                entry.putString("specialty", slot.specialty());
                entry.putInt("loyalty", slot.startingLoyalty());
                generals.add(entry);
            }
            record.put("generals", generals);
            data.put(RECORD, faction.id(), record);
        }
    }

    /** Advances each faction once per in-game day, catching up at most seven days after downtime. */
    public static void simulateIfDue(LivingSocietyData data, long worldDay) {
        for (WarFactionCatalog.Faction faction : WarFactionCatalog.all()) {
            CompoundTag record = data.get(RECORD, faction.id()).orElse(null);
            if (record == null) continue;
            long lastDay = record.getLong("lastSimulatedDay");
            if (worldDay <= lastDay) continue;
            long elapsed = Math.min(7L, worldDay - lastDay);
            for (long day = lastDay + 1L; day <= lastDay + elapsed; day++) {
                simulateDay(record, faction, day);
            }
            record.putLong("lastSimulatedDay", worldDay);
            data.put(RECORD, faction.id(), record);
        }
    }

    private static void simulateDay(CompoundTag record, WarFactionCatalog.Faction faction, long day) {
        ListTag divisions = record.getList("divisions", Tag.TAG_COMPOUND);
        int totalDemand = 0;
        for (int i = 0; i < divisions.size(); i++) {
            totalDemand += Math.max(0, divisions.getCompound(i).getInt("dailyFoodDemand"));
        }
        int food = Math.max(0, record.getInt("food") + 180 - totalDemand);
        int iron = Math.min(100_000, Math.max(0, record.getInt("iron") + 42));
        int coin = Math.min(100_000, Math.max(0, record.getInt("coin") + 28));
        boolean supplied = food >= totalDemand / 2 && iron >= 40;
        for (int i = 0; i < divisions.size(); i++) {
            CompoundTag division = divisions.getCompound(i);
            int morale = clamp(division.getInt("morale") + (supplied ? 1 : -3), 15, 100);
            int troops = Math.max(0, division.getInt("troops"));
            if (supplied && food >= 120 && iron >= 35 && morale >= 55) {
                int recruits = 1 + Math.floorMod(day + division.getString("id").hashCode(), 5);
                troops = Math.min(100_000, troops + recruits);
                food -= 35;
                iron -= 12;
                coin = Math.max(0, coin - 5);
            } else if (!supplied) {
                troops = Math.max(0, troops - Math.max(0, (55 - morale) / 18));
            }
            division.putInt("morale", morale);
            division.putInt("troops", troops);
        }
        ListTag generals = record.getList("generals", Tag.TAG_COMPOUND);
        for (int i = 0; i < generals.size(); i++) {
            CompoundTag general = generals.getCompound(i);
            int divisionIndex = general.getInt("divisionIndex");
            int morale = divisionIndex >= 0 && divisionIndex < divisions.size()
                    ? divisions.getCompound(divisionIndex).getInt("morale") : 50;
            String temperament = general.getString("temperament");
            int shift = morale < 35 ? -2 : morale > 80 && "steadfast".equals(temperament) ? 1 : 0;
            if ("ambitious".equals(temperament) && morale < 55) shift--;
            if ("honour-bound".equals(temperament) && morale < 35) shift--;
            general.putInt("loyalty", clamp(general.getInt("loyalty") + shift, 0, 100));
        }
        record.putInt("food", food);
        record.putInt("iron", iron);
        record.putInt("coin", coin);
        record.putLong("lastDay", day);
    }

    public static String summary(LivingSocietyData data, String factionId) {
        CompoundTag record = data.get(RECORD, factionId).orElse(null);
        if (record == null) return factionId + ": not yet mobilised";
        ListTag divisions = record.getList("divisions", Tag.TAG_COMPOUND);
        ListTag generals = record.getList("generals", Tag.TAG_COMPOUND);
        int troops = 0;
        int moraleTotal = 0;
        for (int i = 0; i < divisions.size(); i++) {
            troops += divisions.getCompound(i).getInt("troops");
            moraleTotal += divisions.getCompound(i).getInt("morale");
        }
        int loyaltyTotal = 0;
        for (int i = 0; i < generals.size(); i++) loyaltyTotal += generals.getCompound(i).getInt("loyalty");
        int avgMorale = divisions.isEmpty() ? 0 : moraleTotal / divisions.size();
        int avgLoyalty = generals.isEmpty() ? 0 : loyaltyTotal / generals.size();
        return record.getString("name") + " — " + troops + " abstract troops, "
                + divisions.size() + " divisions, " + generals.size() + " generals; morale "
                + avgMorale + ", loyalty " + avgLoyalty + ", supplies food/iron/coin "
                + record.getInt("food") + "/" + record.getInt("iron") + "/" + record.getInt("coin");
    }

    public static int divisionCount() { return WarFactionCatalog.get("dreadlord").divisions().size(); }
    public static int generalCount() { return WarFactionCatalog.get("dreadlord").generals().size(); }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
