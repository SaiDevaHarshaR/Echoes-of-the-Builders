package com.ancientbuilders.quest;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Spoiler-neutral starter campaign catalog. Narrative labels and hidden branches are data-layered separately. */
public final class QuestCatalog {
    private static final Map<String, QuestDefinition> DEFINITIONS = new LinkedHashMap<>();

    static {
        register(new QuestDefinition("field_survey", "Field Survey",
                "Begin a record of unusual places and people you encounter.", List.of(
                objective(QuestEventType.BUILDER_CONTACT, "*", "Meet an Ancient Builder."),
                objective(QuestEventType.DISCOVERY, "ancient_ruin", "Record an ancient ruin."),
                objective(QuestEventType.DISCOVERY, "ancient_inscription", "Record an inscription.")), 45));

        register(new QuestDefinition("realm_cartographer", "Realm Cartographer",
                "Record journeys through the other realms.", List.of(
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Visit the Nether."),
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Visit the End.")), 60));

        register(new QuestDefinition("delvers_trial", "Delver's Trial",
                "Test your reasoning and face a major encounter.", List.of(
                objective(QuestEventType.PUZZLE, "*", "Solve a multi-stage mechanism."),
                objective(QuestEventType.BOSS, "*", "Defeat an ancient guardian.")), 100));

        register(new QuestDefinition("builders_chronicler", "Builders' Chronicler",
                "Build a record of the people who inhabit the world.", List.of(
                objective(QuestEventType.BUILDER_CONTACT, "*", "Speak with a Builder."),
                objective(QuestEventType.BUILDER_CONTACT, "*", "Meet another Builder."),
                objective(QuestEventType.BUILDER_CONTACT, "*", "Return for another conversation.")), 75));

        register(new QuestDefinition("ruin_archivist", "Ruin Archivist",
                "Gather evidence from ancient sites.", List.of(
                objective(QuestEventType.DISCOVERY, "ancient_ruin", "Find a ruin."),
                objective(QuestEventType.DISCOVERY, "ancient_marker", "Record a marker."),
                objective(QuestEventType.DISCOVERY, "ancient_inscription", "Decipher an inscription.")), 85));

        register(new QuestDefinition("puzzle_scholar", "Mechanism Scholar",
                "Study the clues and complete an ancient mechanism.", List.of(
                objective(QuestEventType.DISCOVERY, "ancient_inscription", "Locate an inscription."),
                objective(QuestEventType.PUZZLE, "*", "Complete a multi-stage mechanism.")), 90));

        register(new QuestDefinition("realm_wayfarer", "Realm Wayfarer",
                "Prove that you can travel beyond familiar ground.", List.of(
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Enter the Nether."),
                objective(QuestEventType.DISCOVERY, "ancient_ruin", "Record a ruin in your travels."),
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Reach the End.")), 110));

        register(new QuestDefinition("guardian_breaker", "Guardian Breaker",
                "Prepare carefully and overcome an ancient combat challenge.", List.of(
                objective(QuestEventType.DISCOVERY, "ancient_marker", "Find an ancient marker."),
                objective(QuestEventType.PUZZLE, "*", "Solve an ancient mechanism."),
                objective(QuestEventType.BOSS, "*", "Defeat an ancient guardian.")), 125));

        register(new QuestDefinition("camp_steward", "Camp Steward",
                "Help a travelling Builder community establish a place to rest.", List.of(
                objective(QuestEventType.CAMP_FORMED, "*", "Discover a newly formed Builder camp."),
                objective(QuestEventType.CAMP_SUPPLIED, "*", "Contribute useful supplies to a camp."),
                objective(QuestEventType.BUILDER_HELP, "*", "Help a Builder with a project or practical task.")), 95));

        register(new QuestDefinition("quiet_witness", "Quiet Witness",
                "Learn about Builder life by observing rather than interrupting.", List.of(
                objective(QuestEventType.OBSERVATION, "*", "Complete a period of quiet observation."),
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Study a Builder memory anchor."),
                objective(QuestEventType.BUILDER_CONTACT, "*", "Speak with the Builder you observed.")), 90));

        register(new QuestDefinition("private_language", "Signs and Silences",
                "Study repeated gestures and learn enough to understand a private message.", List.of(
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Study a memory anchor."),
                objective(QuestEventType.LANGUAGE_LEARNED, "*", "Reach the first private-language learning milestone."),
                objective(QuestEventType.CODED_NOTE, "*", "Decode a message intended for a Builder.")), 120));

        register(new QuestDefinition("message_bearer", "Message Bearer",
                "Carry a message between members of the Builder community.", List.of(
                objective(QuestEventType.ERRAND_ACCEPTED, "*", "Accept a Builder message errand."),
                objective(QuestEventType.ERRAND_DELIVERED, "*", "Deliver the message to its intended recipient.")), 80));

        register(new QuestDefinition("peaceful_resolution", "A Different Resolution",
                "Discover that not every major encounter must end in combat.", List.of(
                objective(QuestEventType.BOSS_RESOLVED, "noncombat", "Resolve a major encounter without combat.")), 140));

        register(new QuestDefinition("gathering_witness", "Gathering Witness",
                "Notice the bonds and disagreements that shape Builder society.", List.of(
                objective(QuestEventType.MEETING_OBSERVED, "*", "Observe or join a Builder gathering."),
                objective(QuestEventType.BUILDER_CONTACT, "*", "Speak with a Builder after the gathering.")), 75));

        register(new QuestDefinition("realm_archivist", "Archivist of Three Realms",
                "Record traces of the ancient civilization across the dimensions.", List.of(
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Travel to the Nether."),
                objective(QuestEventType.DISCOVERY, "ancient_ruin", "Record a ruin."),
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Travel to the End."),
                objective(QuestEventType.DISCOVERY, "ancient_inscription", "Record an inscription.")), 160));

        register(new QuestDefinition("living_restorer", "The Living Restorer",
                "Turn a discovered place into a site that can serve future generations.", List.of(
                objective(QuestEventType.DISCOVERY, "ancient_ruin", "Discover an ancient site."),
                objective(QuestEventType.PROPERTY_RESTORED, "pavilion", "Restore a claimed site."),
                objective(QuestEventType.BUILDER_HELP, "*", "Help a Builder community after the restoration.")), 180));

        register(new QuestDefinition("world_chronicle", "Chronicle of Strange Days",
                "Witness the rare events that still shape the three realms.", List.of(
                objective(QuestEventType.WORLD_EVENT, "*", "Witness a rare civilization event."),
                objective(QuestEventType.DISCOVERY, "ancient_inscription", "Record an inscription connected to the past."),
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Study a memory preserved by the Builders.")), 150));

        register(new QuestDefinition("civilization_scholar", "A Scholar of Three Realms",
                "Study ancient knowledge and learn how separate civilizations developed.", List.of(
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Study an ancient memory anchor."),
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Study the Nether civilization in its own realm."),
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Study the End civilization in its own realm."),
                objective(QuestEventType.WORLD_EVENT, "*", "Witness a rare event and record its effects.")), 190));

        register(new QuestDefinition("settlement_envoy", "Envoy of the Old Roads",
                "Find an inhabited ancient settlement and build a useful relationship with its people.", List.of(
                objective(QuestEventType.SETTLEMENT_DISCOVERED, "*", "Discover an inhabited civilization settlement."),
                objective(QuestEventType.TRADE, "*", "Complete a fair market exchange."),
                objective(QuestEventType.DIPLOMACY, "positive", "Improve relations through a peaceful choice.")), 170));
        register(new QuestDefinition("family_chronicler", "The Names We Keep",
                "Learn how Builder households preserve bonds across generations.", List.of(
                objective(QuestEventType.FAMILY_MET, "*", "Meet a Builder and learn their place in a household."),
                objective(QuestEventType.OBSERVATION, "*", "Observe ordinary Builder life."),
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Study a memory preserved by a household or community.")), 180));
        register(new QuestDefinition("three_realm_merchant", "The Three-Realm Exchange",
                "Learn how goods and scarcity differ between the three civilizations.", List.of(
                objective(QuestEventType.TRADE, "minecraft:overworld", "Trade with an Overworld civilization."),
                objective(QuestEventType.TRADE, "minecraft:the_nether", "Trade with a Nether civilization."),
                objective(QuestEventType.TRADE, "minecraft:the_end", "Trade with an End civilization.")), 210));

        register(new QuestDefinition("trusted_guard", "A Hand in the Dark",
                "Build a bond strong enough that someone chooses to protect you.", List.of(
                objective(QuestEventType.BUILDER_CONTACT, "*", "Spend time with an Ancient Builder."),
                objective(QuestEventType.BUILDER_RESCUE, "*", "Experience a rare rescue from a trusted Builder.")), 180));

        register(new QuestDefinition("household_chronicle", "Household Chronicle",
                "Learn how an Ancient Builder household changes across generations.", List.of(
                objective(QuestEventType.FAMILY_MET, "*", "Meet a member of a Builder household."),
                objective(QuestEventType.OBSERVATION, "*", "Observe ordinary household life."),
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Study a memory preserved by the household.")), 175));

        register(new QuestDefinition("rivalry_witness", "Between Two Fires",
                "Understand a disagreement without assuming either side is entirely right.", List.of(
                objective(QuestEventType.MEETING_OBSERVED, "*", "Witness a Builder meeting."),
                objective(QuestEventType.RIVALRY_WITNESSED, "*", "Witness a long-standing rivalry."),
                objective(QuestEventType.DIPLOMACY, "*", "Make a diplomatic choice.")), 190));

        register(new QuestDefinition("gift_courier", "The Quiet Gift",
                "Notice the small exchanges that keep a travelling community together.", List.of(
                objective(QuestEventType.GIFT_EXCHANGED, "*", "Witness a Builder-to-Builder gift."),
                objective(QuestEventType.BUILDER_HELP, "*", "Help a Builder with a personal task.")), 115));

        register(new QuestDefinition("settlement_architect", "Stones for Tomorrow",
                "Contribute to a place that may outlast the people who founded it.", List.of(
                objective(QuestEventType.SETTLEMENT_DISCOVERED, "*", "Find an ancient settlement."),
                objective(QuestEventType.STRUCTURE_CONTRIBUTION, "*", "Contribute to a settlement or restoration project."),
                objective(QuestEventType.DIPLOMACY, "positive", "Earn a peaceful response from its people.")), 205));

        register(new QuestDefinition("three_realm_waystone", "The Far-Road Ledger",
                "Follow traces of Builder travel across all three dimensions.", List.of(
                objective(QuestEventType.DIMENSION, "minecraft:overworld", "Record an Overworld journey."),
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Record a Nether journey."),
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Record an End journey.")), 200));

        register(new QuestDefinition("weather_observer", "When the Sky Changes",
                "Study the strange environmental events that gather near ancient communities.", List.of(
                objective(QuestEventType.WORLD_EVENT, "*", "Witness a rare world event."),
                objective(QuestEventType.DISCOVERY, "ancient_inscription", "Record an inscription connected to the event.")), 145));

        register(new QuestDefinition("coded_correspondence", "Letters Without Names",
                "Learn to read a message meant for someone who knows the old signs.", List.of(
                objective(QuestEventType.LANGUAGE_LEARNED, "*", "Learn a private-language milestone."),
                objective(QuestEventType.CODED_NOTE, "*", "Decode a Builder message."),
                objective(QuestEventType.ERRAND_DELIVERED, "*", "Deliver a message to its intended recipient.")), 165));

        register(new QuestDefinition("realm_market", "Markets Beyond the Gate",
                "Learn the value of goods in settlements with different needs.", List.of(
                objective(QuestEventType.SETTLEMENT_DISCOVERED, "*", "Discover a civilization settlement."),
                objective(QuestEventType.TRADE, "*", "Make a fair trade."),
                objective(QuestEventType.TRADE, "*", "Return for a second market exchange.")), 150));

        register(new QuestDefinition("restoration_keeper", "A Place Worth Keeping",
                "Help return an abandoned structure to useful service.", List.of(
                objective(QuestEventType.DISCOVERY, "ancient_ruin", "Discover a ruin."),
                objective(QuestEventType.PROPERTY_RESTORED, "*", "Restore a claimed site."),
                objective(QuestEventType.STRUCTURE_CONTRIBUTION, "*", "Contribute materials or work to the restored place.")), 195));

        register(new QuestDefinition("sentinel_campaign_1", "The First Ancient Trial",
                "Prepare through exploration and understanding before facing the first ancient encounter.", List.of(
                objective(QuestEventType.DISCOVERY, "ancient_puzzle", "Find evidence of an ancient mechanism."),
                objective(QuestEventType.PUZZLE, "*", "Solve an ancient mechanism."),
                objective(QuestEventType.BOSS_VARIANT, "0", "Resolve the first encounter.")), 220));
        register(new QuestDefinition("sentinel_campaign_2", "The Ember Trial",
                "Follow the traces of a civilization shaped by the Nether.", List.of(
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Enter the Nether."),
                objective(QuestEventType.DISCOVERY, "nether_inscription", "Record a Nether inscription."),
                objective(QuestEventType.BOSS_VARIANT, "1", "Resolve the second encounter.")), 240));
        register(new QuestDefinition("sentinel_campaign_3", "The Silent Trial",
                "Learn to interpret signs that are not spoken aloud.", List.of(
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Study a memory anchor."),
                objective(QuestEventType.LANGUAGE_LEARNED, "*", "Learn a private-language milestone."),
                objective(QuestEventType.BOSS_VARIANT, "2", "Resolve the third encounter.")), 260));
        register(new QuestDefinition("sentinel_campaign_4", "The Warden Trial",
                "Build trust and study the traces left by previous generations.", List.of(
                objective(QuestEventType.BUILDER_CONTACT, "*", "Speak with an Ancient Builder."),
                objective(QuestEventType.DISCOVERY, "ancient_marker", "Find an ancient marker."),
                objective(QuestEventType.BOSS_VARIANT, "3", "Resolve the fourth encounter.")), 280));
        register(new QuestDefinition("sentinel_campaign_5", "The Far-Realm Trial",
                "Study the End and the strange events that alter its ruins.", List.of(
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Reach the End."),
                objective(QuestEventType.WORLD_EVENT, "*", "Witness a rare civilization event."),
                objective(QuestEventType.BOSS_VARIANT, "4", "Resolve the fifth encounter.")), 300));
        register(new QuestDefinition("sentinel_campaign_6", "The Final Ancient Trial",
                "Bring together knowledge, diplomacy and experience from all three realms.", List.of(
                objective(QuestEventType.RESEARCH, "*", "Develop ancient research."),
                objective(QuestEventType.DIPLOMACY, "*", "Influence a civilization through diplomacy."),
                objective(QuestEventType.BOSS_VARIANT, "5", "Resolve the sixth encounter.")), 360));

        register(new QuestDefinition("waystone_keeper", "Keeper of the Waystones",
                "Trace the old paths and leave useful records for the next traveller.", List.of(
                objective(QuestEventType.DIMENSION, "minecraft:overworld", "Record a journey in the Overworld."),
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Record a journey through the Nether."),
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Record a journey through the End."),
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Preserve a memory at an ancient anchor.")), 210));
        register(new QuestDefinition("keeper_of_stories", "The Keeper of Stories",
                "Collect personal accounts without confusing memory with certainty.", List.of(
                objective(QuestEventType.BUILDER_CONTACT, "*", "Speak with an Ancient Builder."),
                objective(QuestEventType.FAMILY_MET, "*", "Meet a household member."),
                objective(QuestEventType.OBSERVATION, "*", "Observe ordinary life."),
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Study a preserved recollection.")), 190));
        register(new QuestDefinition("quiet_diplomat", "A Quiet Diplomat",
                "Resolve a disagreement through patience and careful listening.", List.of(
                objective(QuestEventType.MEETING_OBSERVED, "*", "Witness a Builder meeting."),
                objective(QuestEventType.RIVALRY_WITNESSED, "*", "Understand a rivalry."),
                objective(QuestEventType.DIPLOMACY, "positive", "Make a peaceful diplomatic choice.")), 205));
        register(new QuestDefinition("camp_supply_route", "Supplies Along the Road",
                "Help a travelling group remain safe and well supplied.", List.of(
                objective(QuestEventType.CAMP_FORMED, "*", "Find a temporary Builder camp."),
                objective(QuestEventType.CAMP_SUPPLIED, "*", "Supply a camp."),
                objective(QuestEventType.ERRAND_DELIVERED, "*", "Deliver a requested item or message.")), 155));
        register(new QuestDefinition("the_artisan_path", "Hands That Remember",
                "Learn how craft traditions are carried from one generation to another.", List.of(
                objective(QuestEventType.FAMILY_MET, "*", "Meet a member of a Builder household."),
                objective(QuestEventType.STRUCTURE_CONTRIBUTION, "*", "Contribute to a lasting project."),
                objective(QuestEventType.BUILDER_HELP, "*", "Help a Builder with practical work.")), 175));
        register(new QuestDefinition("the_observer_path", "Without a Footstep",
                "Learn what changes when you watch without interrupting.", List.of(
                objective(QuestEventType.OBSERVATION, "*", "Complete a quiet observation."),
                objective(QuestEventType.MEETING_OBSERVED, "*", "Witness a gathering from a respectful distance."),
                objective(QuestEventType.DISCOVERY, "ancient_marker", "Record a marker you noticed while observing.")), 145));
        register(new QuestDefinition("relic_researcher", "The Relic Researcher",
                "Study the uses and costs of ancient objects before relying on them.", List.of(
                objective(QuestEventType.DISCOVERY, "ancient_relic", "Record an ancient relic."),
                objective(QuestEventType.RESEARCH, "*", "Develop ancient research."),
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Study the history of an artifact.")), 185));
        register(new QuestDefinition("three_realm_restorer", "Restoration Without Borders",
                "Preserve a useful place and record the knowledge needed to maintain it.", List.of(
                objective(QuestEventType.DISCOVERY, "ancient_ruin", "Find a place in need of restoration."),
                objective(QuestEventType.PROPERTY_RESTORED, "*", "Restore a claimed site."),
                objective(QuestEventType.STRUCTURE_CONTRIBUTION, "*", "Contribute to its continued use.")), 200));
        register(new QuestDefinition("the_household_bond", "A Place at the Table",
                "Build trust with a household through repeated acts of care.", List.of(
                objective(QuestEventType.FAMILY_MET, "*", "Meet a household member."),
                objective(QuestEventType.BUILDER_HELP, "*", "Help someone in the household."),
                objective(QuestEventType.GIFT_EXCHANGED, "*", "Witness or facilitate a gift."),
                objective(QuestEventType.BUILDER_CONTACT, "*", "Return for another conversation.")), 180));
        register(new QuestDefinition("language_archivist", "The Language Archivist",
                "Collect signs, learn their context and preserve a difficult message.", List.of(
                objective(QuestEventType.DISCOVERY, "ancient_inscription", "Find an inscription."),
                objective(QuestEventType.LANGUAGE_LEARNED, "*", "Learn an ancient-language milestone."),
                objective(QuestEventType.CODED_NOTE, "*", "Decode a private message.")), 175));
        register(new QuestDefinition("realm_peacemaker", "Peace Across Realms",
                "Use understanding rather than force when tensions rise.", List.of(
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Visit the Nether."),
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Visit the End."),
                objective(QuestEventType.DIPLOMACY, "*", "Make a diplomatic choice."),
                objective(QuestEventType.BOSS_RESOLVED, "noncombat", "Resolve a major encounter peacefully.")), 260));
        register(new QuestDefinition("weather_chronicler", "A Record of Strange Weather",
                "Document environmental changes and their effect on the people nearby.", List.of(
                objective(QuestEventType.WORLD_EVENT, "*", "Witness an unusual world event."),
                objective(QuestEventType.OBSERVATION, "*", "Observe how residents respond."),
                objective(QuestEventType.DISCOVERY, "ancient_inscription", "Record a related inscription.")), 150));
        register(new QuestDefinition("gift_of_trust", "The Weight of a Gift",
                "Notice how trust is built through gestures that ask for no reward.", List.of(
                objective(QuestEventType.GIFT_EXCHANGED, "*", "Witness a Builder gift."),
                objective(QuestEventType.BUILDER_HELP, "*", "Help a Builder."),
                objective(QuestEventType.DIPLOMACY, "positive", "Make a peaceful choice.")), 140));
        register(new QuestDefinition("the_long_record", "A Life in the Margins",
                "Build a careful record of people, places and events over time.", List.of(
                objective(QuestEventType.BUILDER_CONTACT, "*", "Meet an Ancient Builder."),
                objective(QuestEventType.DISCOVERY, "ancient_ruin", "Record a ruin."),
                objective(QuestEventType.WORLD_EVENT, "*", "Witness a rare event."),
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Preserve a memory."),
                objective(QuestEventType.FAMILY_MET, "*", "Meet a household member.")), 230));


        // 0.19.0: deeper social, settlement, migration and non-combat progression chains.
        register(new QuestDefinition("the_rescue_vow", "The Rescue Vow",
                "Earn the confidence of a community through a moment of genuine danger.", List.of(
                objective(QuestEventType.BUILDER_CONTACT, "*", "Meet an Ancient Builder."),
                objective(QuestEventType.BUILDER_RESCUE, "*", "Witness or receive a Builder rescue."),
                objective(QuestEventType.BUILDER_HELP, "*", "Return the kindness with practical help.")), 210));
        register(new QuestDefinition("the_rivalry_record", "A History Between Friends",
                "Understand a long-running disagreement without rushing to judgment.", List.of(
                objective(QuestEventType.RIVALRY_WITNESSED, "*", "Witness a Builder rivalry."),
                objective(QuestEventType.MEETING_OBSERVED, "*", "Observe a discussion between residents."),
                objective(QuestEventType.DIPLOMACY, "positive", "Help the parties find common ground.")), 200));
        register(new QuestDefinition("gifts_without_price", "Gifts Without Price",
                "Follow the quiet network of gifts exchanged between residents.", List.of(
                objective(QuestEventType.GIFT_EXCHANGED, "*", "Witness a Builder-to-Builder gift."),
                objective(QuestEventType.BUILDER_CONTACT, "*", "Speak with one of the residents."),
                objective(QuestEventType.STRUCTURE_CONTRIBUTION, "*", "Contribute to a shared project.")), 165));
        register(new QuestDefinition("the_moving_household", "A Home on the Road",
                "Follow a household through a long journey and learn what makes a place home.", List.of(
                objective(QuestEventType.FAMILY_MET, "*", "Meet a household member."),
                objective(QuestEventType.OBSERVATION, "*", "Observe ordinary household life."),
                objective(QuestEventType.WORLD_EVENT, "*", "Witness a change in the wider world.")), 190));
        register(new QuestDefinition("keeper_of_boundaries", "Keeper of Boundaries",
                "Help neighbouring communities manage a shared resource fairly.", List.of(
                objective(QuestEventType.SETTLEMENT_DISCOVERED, "*", "Find an inhabited settlement."),
                objective(QuestEventType.TRADE, "*", "Complete a fair exchange."),
                objective(QuestEventType.DIPLOMACY, "positive", "Reach a peaceful agreement.")), 215));
        register(new QuestDefinition("the_old_watch", "The Old Watch",
                "Study the signs that appear before a rare disturbance.", List.of(
                objective(QuestEventType.OBSERVATION, "*", "Observe the environment carefully."),
                objective(QuestEventType.WORLD_EVENT, "*", "Witness a rare world event."),
                objective(QuestEventType.DISCOVERY, "ancient_marker", "Record a nearby ancient marker.")), 170));
        register(new QuestDefinition("repairers_of_memory", "Repairers of Memory",
                "Preserve several records while respecting the uncertainty in each account.", List.of(
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Study a memory anchor."),
                objective(QuestEventType.CODED_NOTE, "*", "Decode a private note."),
                objective(QuestEventType.DISCOVERY, "ancient_inscription", "Record an inscription.")), 195));
        register(new QuestDefinition("the_three_gifts", "Three Gifts, Three Realms",
                "Carry the spirit of exchange across the three dimensions.", List.of(
                objective(QuestEventType.DIMENSION, "minecraft:overworld", "Begin in the Overworld."),
                objective(QuestEventType.GIFT_EXCHANGED, "*", "Witness a gift between residents."),
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Travel through the Nether."),
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Reach the End.")), 225));
        register(new QuestDefinition("the_patient_teacher", "The Patient Teacher",
                "Learn through observation, conversation and repeated practice.", List.of(
                objective(QuestEventType.OBSERVATION, "*", "Complete a quiet observation."),
                objective(QuestEventType.BUILDER_CONTACT, "*", "Ask a Builder about their work."),
                objective(QuestEventType.LANGUAGE_LEARNED, "*", "Learn a private-language milestone.")), 185));
        register(new QuestDefinition("the_architects_mark", "The Architect's Mark",
                "Leave a lasting contribution to a place that others can use.", List.of(
                objective(QuestEventType.DISCOVERY, "ancient_ruin", "Find a site worth restoring."),
                objective(QuestEventType.PROPERTY_RESTORED, "*", "Restore a claimed property."),
                objective(QuestEventType.STRUCTURE_CONTRIBUTION, "*", "Contribute to a lasting structure.")), 235));
        register(new QuestDefinition("the_camp_defender", "The Camp Defender",
                "Help a temporary camp survive long enough to become a community.", List.of(
                objective(QuestEventType.CAMP_FORMED, "*", "Discover a Builder camp."),
                objective(QuestEventType.CAMP_SUPPLIED, "*", "Bring needed supplies."),
                objective(QuestEventType.BUILDER_HELP, "*", "Help a resident complete a task.")), 180));
        register(new QuestDefinition("the_secret_correspondent", "The Secret Correspondent",
                "Carry a private message without exposing it to the wrong audience.", List.of(
                objective(QuestEventType.ERRAND_ACCEPTED, "*", "Accept a confidential errand."),
                objective(QuestEventType.CODED_NOTE, "*", "Decode a protected note."),
                objective(QuestEventType.ERRAND_DELIVERED, "*", "Deliver the message.")), 205));
        register(new QuestDefinition("the_witness_of_trials", "Witness of the Trials",
                "Study several guardian encounters and the different ways they can end.", List.of(
                objective(QuestEventType.BOSS_VARIANT, "0", "Resolve one ancient trial."),
                objective(QuestEventType.BOSS_VARIANT, "2", "Resolve another distinct trial."),
                objective(QuestEventType.BOSS_RESOLVED, "noncombat", "Find a peaceful resolution.")), 280));
        register(new QuestDefinition("the_realm_mediator", "The Realm Mediator",
                "Build understanding between communities separated by dimension.", List.of(
                objective(QuestEventType.SETTLEMENT_DISCOVERED, "*", "Discover a settlement."),
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Travel to the Nether."),
                objective(QuestEventType.DIPLOMACY, "positive", "Make a peaceful diplomatic choice."),
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Travel to the End.")), 250));
        register(new QuestDefinition("the_household_archive", "The Household Archive",
                "Preserve the stories and names that connect generations.", List.of(
                objective(QuestEventType.FAMILY_MET, "*", "Meet a member of a household."),
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Study a family memory."),
                objective(QuestEventType.OBSERVATION, "*", "Observe the household over time.")), 200));
        register(new QuestDefinition("the_wayfarers_signal", "A Signal on the Old Road",
                "Follow a trail left by travellers who crossed between realms.", List.of(
                objective(QuestEventType.DISCOVERY, "ancient_marker", "Find a trail marker."),
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Follow the trail into the Nether."),
                objective(QuestEventType.ERRAND_DELIVERED, "*", "Deliver a message found along the route.")), 215));
        register(new QuestDefinition("the_gathering_voice", "A Voice at the Gathering",
                "Listen carefully when a community decides what it will become.", List.of(
                objective(QuestEventType.MEETING_OBSERVED, "*", "Witness a Builder meeting."),
                objective(QuestEventType.RIVALRY_WITNESSED, "*", "Understand a disagreement."),
                objective(QuestEventType.DIPLOMACY, "positive", "Support a peaceful outcome.")), 190));
        register(new QuestDefinition("the_language_of_marks", "The Language of Marks",
                "Learn to interpret the marks that Builders leave for one another.", List.of(
                objective(QuestEventType.DISCOVERY, "ancient_marker", "Find a marked place."),
                objective(QuestEventType.LANGUAGE_LEARNED, "*", "Learn a gesture or phrase."),
                objective(QuestEventType.CODED_NOTE, "*", "Decode a Builder message.")), 220));
        register(new QuestDefinition("the_long_service", "A Long Service",
                "Build trust through repeated, practical acts rather than a single grand gesture.", List.of(
                objective(QuestEventType.BUILDER_CONTACT, "*", "Meet a Builder."),
                objective(QuestEventType.BUILDER_HELP, "*", "Help a Builder."),
                objective(QuestEventType.CAMP_SUPPLIED, "*", "Support a travelling camp."),
                objective(QuestEventType.GIFT_EXCHANGED, "*", "Witness a gift exchange.")), 240));
        register(new QuestDefinition("the_archive_of_three_skies", "Archive of Three Skies",
                "Collect the different records preserved across the three realms.", List.of(
                objective(QuestEventType.DIMENSION, "minecraft:overworld", "Record the Overworld."),
                objective(QuestEventType.DISCOVERY, "ancient_inscription", "Record an inscription."),
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Record the Nether."),
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Record the End."),
                objective(QuestEventType.RESEARCH, "*", "Complete a research milestone.")), 270));
        register(new QuestDefinition("the_civilization_chronicle", "Chronicle of a Living Civilization",
                "Learn how a settlement changes through prosperity, shortage and cooperation.", List.of(
                objective(QuestEventType.SETTLEMENT_DISCOVERED, "*", "Discover a living settlement."),
                objective(QuestEventType.TRADE, "*", "Trade with its residents."),
                objective(QuestEventType.WORLD_EVENT, "*", "Witness an event that affects the community."),
                objective(QuestEventType.BUILDER_HELP, "*", "Help the residents respond.")), 245));

        register(new QuestDefinition("the_returning_wayfarer", "The Returning Wayfarer",
                "Build a record of the journeys that connect Builder communities.", List.of(
                objective(QuestEventType.BUILDER_CONTACT, "*", "Meet an Ancient Builder and learn their concerns."),
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Travel to the Nether."),
                objective(QuestEventType.ERRAND_ACCEPTED, "*", "Accept a task that depends on a safe route."),
                objective(QuestEventType.ERRAND_DELIVERED, "*", "Complete the return journey.")), 285));
        register(new QuestDefinition("the_patient_mechanist", "The Patient Mechanist",
                "Study a mechanism carefully and preserve what its builders intended others to learn.", List.of(
                objective(QuestEventType.DISCOVERY, "ancient_puzzle", "Find evidence of an ancient mechanism."),
                objective(QuestEventType.PUZZLE, "ancient_rune_sequence", "Complete the rune sequence."),
                objective(QuestEventType.RESEARCH, "*", "Develop a research milestone."),
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Preserve a useful observation.")), 290));
        register(new QuestDefinition("the_craft_between_households", "Craft Between Households",
                "Help different households contribute to a shared practical project.", List.of(
                objective(QuestEventType.FAMILY_MET, "*", "Meet a Builder household."),
                objective(QuestEventType.BUILDER_HELP, "*", "Help a resident with a practical task."),
                objective(QuestEventType.STRUCTURE_CONTRIBUTION, "*", "Contribute to a shared structure."),
                objective(QuestEventType.GIFT_EXCHANGED, "*", "Witness a gift exchanged between residents.")), 275));
        register(new QuestDefinition("the_far_realm_record", "The Far-Realm Record",
                "Compare observations from distant realms without assuming they share the same needs.", List.of(
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Record a Nether journey."),
                objective(QuestEventType.WORLD_EVENT, "*", "Witness a rare world event."),
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Record an End journey."),
                objective(QuestEventType.DISCOVERY, "ancient_inscription", "Study an inscription encountered during exploration.")), 320));
        register(new QuestDefinition("the_listeners_accord", "The Listener's Accord",
                "Understand a disagreement by hearing its participants and checking the evidence.", List.of(
                objective(QuestEventType.MEETING_OBSERVED, "*", "Witness a Builder meeting."),
                objective(QuestEventType.RIVALRY_WITNESSED, "*", "Witness a disagreement between residents."),
                objective(QuestEventType.DISCOVERY, "ancient_marker", "Find a record relevant to the dispute."),
                objective(QuestEventType.DIPLOMACY, "positive", "Support a peaceful resolution.")), 300));
        register(new QuestDefinition("the_keeper_of_aftermath", "Keeper of the Aftermath",
                "Make sure the people and places affected by a major encounter are not forgotten.", List.of(
                objective(QuestEventType.BOSS, "*", "Face an ancient guardian encounter."),
                objective(QuestEventType.OBSERVATION, "*", "Observe the community after the encounter."),
                objective(QuestEventType.BUILDER_HELP, "*", "Help a Builder with the recovery effort."),
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Preserve an account of what happened.")), 330));

        register(new QuestDefinition("the_fourth_watch", "The Fourth Watch",
                "Learn how residents keep one another safe without turning every disagreement into a threat.", List.of(
                objective(QuestEventType.MEETING_OBSERVED, "joined", "Join a community gathering."),
                objective(QuestEventType.RIVALRY_WITNESSED, "*", "Witness a disagreement between residents."),
                objective(QuestEventType.OBSERVATION, "*", "Observe how the community responds."),
                objective(QuestEventType.DIPLOMACY, "positive", "Support a peaceful decision.")), 245));
        register(new QuestDefinition("the_household_waystone", "The Household Waystone",
                "Help a household preserve a route that matters to several generations.", List.of(
                objective(QuestEventType.FAMILY_MET, "*", "Meet a member of a Builder household."),
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Study a memory anchor connected to a community."),
                objective(QuestEventType.DISCOVERY, "ancient_marker", "Record a marker along a route."),
                objective(QuestEventType.STRUCTURE_CONTRIBUTION, "*", "Contribute to a lasting structure.")), 260));
        register(new QuestDefinition("the_archivists_circuit", "The Archivist's Circuit",
                "Compare research from separate realms and preserve the sources behind each conclusion.", List.of(
                objective(QuestEventType.DISCOVERY, "ancient_inscription", "Record an inscription."),
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Travel to the Nether."),
                objective(QuestEventType.RESEARCH, "nether_studies", "Advance Nether research."),
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Travel to the End."),
                objective(QuestEventType.RESEARCH, "end_studies", "Advance End research.")), 310));
        register(new QuestDefinition("the_caravan_oath", "The Caravan Oath",
                "Support a travelling community through preparation, delivery and a safe arrival.", List.of(
                objective(QuestEventType.CAMP_FORMED, "*", "Discover a travelling camp."),
                objective(QuestEventType.CAMP_SUPPLIED, "*", "Supply a camp with needed resources."),
                objective(QuestEventType.ERRAND_ACCEPTED, "*", "Accept a delivery for the travelling community."),
                objective(QuestEventType.ERRAND_DELIVERED, "*", "Deliver the message or requested goods.")), 280));
        register(new QuestDefinition("the_restorers_register", "The Restorer's Register",
                "Record a site's condition, restore it carefully and make the result useful to its neighbours.", List.of(
                objective(QuestEventType.DISCOVERY, "ancient_ruin", "Record a ruin in need of care."),
                objective(QuestEventType.RESEARCH, "engineering", "Advance engineering research."),
                objective(QuestEventType.PROPERTY_RESTORED, "pavilion", "Restore a pavilion."),
                objective(QuestEventType.BUILDER_HELP, "project_idea", "Offer a practical project idea.")), 300));
        register(new QuestDefinition("the_language_keep", "The Language Keep",
                "Learn a phrase, examine how it changes with context and preserve a message accurately.", List.of(
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Study a memory anchor."),
                objective(QuestEventType.LANGUAGE_LEARNED, "*", "Learn a private-language milestone."),
                objective(QuestEventType.CODED_NOTE, "*", "Decode a Builder note."),
                objective(QuestEventType.ERRAND_DELIVERED, "*", "Carry the message to its intended recipient.")), 275));
        register(new QuestDefinition("the_peacekeepers_record", "The Peacekeeper's Record",
                "Understand a conflict from several perspectives before helping its participants decide what follows.", List.of(
                objective(QuestEventType.MEETING_OBSERVED, "spied", "Witness a private meeting from a distance."),
                objective(QuestEventType.RIVALRY_WITNESSED, "long_distance", "Witness a distant rivalry."),
                objective(QuestEventType.DISCOVERY, "ancient_inscription", "Find an independent written record."),
                objective(QuestEventType.DIPLOMACY, "positive", "Support a peaceful outcome.")), 320));
        register(new QuestDefinition("the_guardians_student", "The Guardian's Student",
                "Prepare, study and resolve one of the later guardian trials.", List.of(
                objective(QuestEventType.DISCOVERY, "ancient_marker", "Find an ancient marker."),
                objective(QuestEventType.PUZZLE, "ancient_rune_sequence", "Complete the rune sequence."),
                objective(QuestEventType.BOSS_VARIANT, "3", "Resolve the fourth guardian trial."),
                objective(QuestEventType.BOSS_RESOLVED, "combat", "Record a combat resolution.")), 345));
        register(new QuestDefinition("the_last_three_trials", "The Last Three Trials",
                "Record the final set of trials and consider different outcomes rather than counting victories alone.", List.of(
                objective(QuestEventType.BOSS_VARIANT, "3", "Resolve the fourth guardian trial."),
                objective(QuestEventType.BOSS_VARIANT, "4", "Resolve the fifth guardian trial."),
                objective(QuestEventType.BOSS_VARIANT, "5", "Resolve the sixth guardian trial.")), 390));
        register(new QuestDefinition("the_shared_promise", "The Shared Promise",
                "Carry a promise between people without changing its meaning or claiming that it has been fulfilled.", List.of(
                objective(QuestEventType.BUILDER_CONTACT, "*", "Meet an Ancient Builder."),
                objective(QuestEventType.ERRAND_ACCEPTED, "*", "Accept a message or task."),
                objective(QuestEventType.CODED_NOTE, "*", "Decode the sender's note."),
                objective(QuestEventType.ERRAND_DELIVERED, "*", "Deliver the message faithfully.")), 255));
        register(new QuestDefinition("the_end_market", "The Quiet End Market",
                "Learn how an End settlement handles exchange, scarcity and the needs of its residents.", List.of(
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Travel to the End."),
                objective(QuestEventType.SETTLEMENT_DISCOVERED, "minecraft:the_end", "Discover an End settlement."),
                objective(QuestEventType.TRADE, "minecraft:the_end", "Complete a fair End-market exchange."),
                objective(QuestEventType.OBSERVATION, "*", "Observe ordinary life in the settlement.")), 330));
        register(new QuestDefinition("the_nether_supply_line", "The Nether Supply Line",
                "Study how a community maintains supplies in a difficult realm.", List.of(
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Travel to the Nether."),
                objective(QuestEventType.SETTLEMENT_DISCOVERED, "minecraft:the_nether", "Discover a Nether settlement."),
                objective(QuestEventType.TRADE, "minecraft:the_nether", "Complete a fair exchange."),
                objective(QuestEventType.CAMP_SUPPLIED, "*", "Help supply a travelling camp.")), 315));
        register(new QuestDefinition("the_keeper_of_small_things", "Keeper of Small Things",
                "Preserve ordinary moments that might otherwise be left out of a grand historical account.", List.of(
                objective(QuestEventType.FAMILY_MET, "*", "Meet a Builder household member."),
                objective(QuestEventType.GIFT_EXCHANGED, "*", "Witness a gift exchange."),
                objective(QuestEventType.OBSERVATION, "*", "Observe a resident's daily routine."),
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Preserve a meaningful memory.")), 250));
        register(new QuestDefinition("the_field_engineers", "Field Engineers",
                "Help a settlement turn a research insight into a practical improvement.", List.of(
                objective(QuestEventType.RESEARCH, "engineering", "Advance engineering research."),
                objective(QuestEventType.BUILDER_HELP, "project_idea", "Offer a useful design idea."),
                objective(QuestEventType.STRUCTURE_CONTRIBUTION, "signature_project", "Contribute to a signature project."),
                objective(QuestEventType.PROPERTY_RESTORED, "pavilion", "Help restore a public place.")), 305));
        register(new QuestDefinition("the_weather_observer", "The Weather Observer's Ledger",
                "Record a rare weather event, compare its effects and help residents prepare without inventing an omen.", List.of(
                objective(QuestEventType.WORLD_EVENT, "builder_weather", "Witness a Builder weather event."),
                objective(QuestEventType.OBSERVATION, "*", "Observe its effect on local routines."),
                objective(QuestEventType.CAMP_SUPPLIED, "*", "Help a camp prepare its supplies."),
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Preserve the observations.")), 285));
        register(new QuestDefinition("the_wayfarers_compact", "The Wayfarer's Compact",
                "Connect the Overworld, Nether and End through careful travel, fair exchange and reliable records.", List.of(
                objective(QuestEventType.DIMENSION, "minecraft:overworld", "Record an Overworld journey."),
                objective(QuestEventType.TRADE, "minecraft:overworld", "Complete an Overworld exchange."),
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Record a Nether journey."),
                objective(QuestEventType.TRADE, "minecraft:the_nether", "Complete a Nether exchange."),
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Record an End journey.")), 375));
        register(new QuestDefinition("the_careful_stewardship", "Careful Stewardship",
                "Help a settlement balance immediate needs, fair trade and long-term restoration.", List.of(
                objective(QuestEventType.CAMP_SUPPLIED, "*", "Contribute supplies to a community."),
                objective(QuestEventType.TRADE, "*", "Complete a fair market exchange."),
                objective(QuestEventType.RESEARCH, "engineering", "Advance practical research."),
                objective(QuestEventType.PROPERTY_RESTORED, "pavilion", "Restore a public place.")), 330));
        register(new QuestDefinition("the_witnesses_circle", "The Witnesses' Circle",
                "Learn how different accounts shape a community's response to a difficult event.", List.of(
                objective(QuestEventType.MEETING_OBSERVED, "spied", "Observe a private gathering respectfully."),
                objective(QuestEventType.BUILDER_CONTACT, "*", "Speak with one of the participants."),
                objective(QuestEventType.RIVALRY_WITNESSED, "*", "Witness a disagreement between residents."),
                objective(QuestEventType.DIPLOMACY, "positive", "Support a peaceful outcome.")), 315));
        register(new QuestDefinition("the_slow_restoration", "The Slow Restoration",
                "Restore a place through research, practical work and shared community purpose.", List.of(
                objective(QuestEventType.DISCOVERY, "ancient_ruin", "Find a place in need of restoration."),
                objective(QuestEventType.RESEARCH, "engineering", "Study the structure's needs."),
                objective(QuestEventType.PROPERTY_RESTORED, "pavilion", "Restore the public pavilion."),
                objective(QuestEventType.STRUCTURE_CONTRIBUTION, "signature_project", "Contribute to a lasting community project.")), 350));
        register(new QuestDefinition("the_wandering_archive", "The Wandering Archive",
                "Compare records from the Nether and End while preserving where each account came from.", List.of(
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Travel to the Nether."),
                objective(QuestEventType.DISCOVERY, "nether_inscription", "Record a Nether inscription."),
                objective(QuestEventType.RESEARCH, "nether_studies", "Advance Nether research."),
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Travel to the End."),
                objective(QuestEventType.RESEARCH, "end_studies", "Advance End research.")), 365));
        register(new QuestDefinition("the_household_watch", "The Household Watch",
                "Support a household by learning its routines, witnessing its bonds and helping without taking control.", List.of(
                objective(QuestEventType.FAMILY_MET, "*", "Meet a Builder household member."),
                objective(QuestEventType.OBSERVATION, "*", "Observe a household routine."),
                objective(QuestEventType.GIFT_EXCHANGED, "*", "Witness a gift exchanged between residents."),
                objective(QuestEventType.BUILDER_HELP, "*", "Offer practical help when asked.")), 290));
        register(new QuestDefinition("the_aftercare_record", "The Aftercare Record",
                "Record how a community recovers after a major encounter, whatever its outcome.", List.of(
                objective(QuestEventType.BOSS_RESOLVED, "*", "Record the resolution of a major encounter."),
                objective(QuestEventType.FAMILY_MET, "*", "Meet someone affected by the event."),
                objective(QuestEventType.BUILDER_RESCUE, "*", "Help a Builder in danger or accept that help was refused."),
                objective(QuestEventType.DIPLOMACY, "positive", "Support a constructive community decision.")), 360));
        register(new QuestDefinition("the_weather_and_work", "Weather and Work",
                "Observe an unusual event and help residents adapt their routines in practical ways.", List.of(
                objective(QuestEventType.WORLD_EVENT, "*", "Witness a rare world event."),
                objective(QuestEventType.OBSERVATION, "*", "Observe how daily life changes."),
                objective(QuestEventType.CAMP_SUPPLIED, "*", "Help prepare useful supplies."),
                objective(QuestEventType.STRUCTURE_CONTRIBUTION, "*", "Contribute to a shared improvement.")), 325));
        register(new QuestDefinition("the_three_realm_register", "The Three-Realm Register",
                "Create a careful travel record that connects discoveries and messages across all three realms.", List.of(
                objective(QuestEventType.DIMENSION, "minecraft:overworld", "Begin a record in the Overworld."),
                objective(QuestEventType.DISCOVERY, "ancient_inscription", "Record an inscription."),
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Continue the record in the Nether."),
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Complete the journey in the End."),
                objective(QuestEventType.CODED_NOTE, "*", "Preserve a coded message.")), 390));
        register(new QuestDefinition("the_civic_engineer", "The Civic Engineer",
                "Study a settlement as a working place: inspect its facilities, understand its needs and support a lasting improvement.", List.of(
                objective(QuestEventType.SETTLEMENT_DISCOVERED, "*", "Discover an inhabited settlement."),
                objective(QuestEventType.SETTLEMENT_SURVEYED, "*", "Study its physical farms and facilities while nearby."),
                objective(QuestEventType.RESEARCH, "engineering", "Advance practical engineering research."),
                objective(QuestEventType.STRUCTURE_CONTRIBUTION, "signature_project", "Contribute to a lasting civic project.")), 420));
        register(new QuestDefinition("the_working_fields", "The Working Fields",
                "Learn how farms, daily routines and community stores depend on one another.", List.of(
                objective(QuestEventType.SETTLEMENT_SURVEYED, "*", "Inspect a settlement's working fields."),
                objective(QuestEventType.OBSERVATION, "*", "Observe a resident's daily routine."),
                objective(QuestEventType.CAMP_SUPPLIED, "*", "Help a community prepare supplies."),
                objective(QuestEventType.BUILDER_HELP, "*", "Complete a practical task for a Builder.")), 385));
        register(new QuestDefinition("the_three_realm_storehouses", "The Three-Realm Storehouses",
                "Compare how three distant settlements adapt their facilities to their own environments.", List.of(
                objective(QuestEventType.SETTLEMENT_SURVEYED, "minecraft:overworld", "Survey a settlement in the Overworld."),
                objective(QuestEventType.SETTLEMENT_SURVEYED, "minecraft:the_nether", "Survey a settlement in the Nether."),
                objective(QuestEventType.SETTLEMENT_SURVEYED, "minecraft:the_end", "Survey a settlement in the End."),
                objective(QuestEventType.DIPLOMACY, "positive", "Support a constructive exchange between communities.")), 460));
        register(new QuestDefinition("the_archive_and_forge", "The Archive and the Forge",
                "Compare practical craft with the preservation of knowledge, then record what each contributes to a settlement.", List.of(
                objective(QuestEventType.SETTLEMENT_SURVEYED, "*", "Survey a settlement's physical facilities."),
                objective(QuestEventType.RESEARCH, "engineering", "Study a practical discipline."),
                objective(QuestEventType.RESEARCH, "end_studies", "Advance research in another realm."),
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Preserve a personal account alongside the technical record.")), 405));
        register(new QuestDefinition("the_reserve_and_the_road", "The Reserve and the Road",
                "Follow the relationship between local resources, fair exchange and the routes that connect communities.", List.of(
                objective(QuestEventType.SETTLEMENT_SURVEYED, "*", "Inspect a settlement's farms and storage facilities."),
                objective(QuestEventType.TRADE, "*", "Complete a fair market exchange."),
                objective(QuestEventType.DIPLOMACY, "positive", "Improve relations through a peaceful choice."),
                objective(QuestEventType.WORLD_EVENT, "*", "Witness a wider event affecting the region.")), 410));
        register(new QuestDefinition("the_shared_storehouse", "The Shared Storehouse",
                "Learn the difference between a community's physical goods and its wider reserve ledger. Make a deliberate contribution, then take only what the household needs.", List.of(
                objective(QuestEventType.SETTLEMENT_SURVEYED, "*", "Inspect a settlement's physical infrastructure."),
                objective(QuestEventType.STOCKPILE_USED, "deposit", "Place useful supplies into a designated settlement barrel."),
                objective(QuestEventType.STOCKPILE_USED, "withdraw", "Withdraw a measured amount from the physical stockpile.")), 430));
        register(new QuestDefinition("the_growers_harvest", "The Growers' Harvest",
                "Watch the settlement's growers tend a real field. Their work follows the ordinary crop cycle and leaves the harvest in the world for residents and travellers to collect.", List.of(
                objective(QuestEventType.SETTLEMENT_SURVEYED, "*", "Survey a settlement with its farms and work sites."),
                objective(QuestEventType.CROP_HARVESTED, "wheat", "Witness a Builder harvest and replant a mature wheat crop."),
                objective(QuestEventType.CROP_HARVESTED, "wheat", "Witness a second harvest from the settlement fields."),
                objective(QuestEventType.CROP_HARVESTED, "wheat", "Witness a third harvest from the settlement fields.")), 440));
        register(new QuestDefinition("the_herbalists_gathering", "The Herbalists' Gathering",
                "Observe a Builder herbalist harvest a mature sweet-berry bush. The bush is replanted to regrow, and the berries come from its ordinary vanilla loot table.", List.of(
                objective(QuestEventType.SETTLEMENT_SURVEYED, "*", "Survey an inhabited settlement."),
                objective(QuestEventType.HERB_GATHERED, "sweet_berry_bush", "Witness a herbalist gather ripe berries."),
                objective(QuestEventType.HERB_GATHERED, "sweet_berry_bush", "Return and witness another gathering.")), 330));
        register(new QuestDefinition("the_fields_and_the_garden", "Fields and Gardens",
                "Learn how a settlement's growers and herbalists contribute to daily life through ordinary crop cycles and careful gathering.", List.of(
                objective(QuestEventType.CROP_HARVESTED, "wheat", "Witness a Builder harvest a mature wheat crop."),
                objective(QuestEventType.HERB_GATHERED, "sweet_berry_bush", "Witness a Builder gather ripe berries."),
                objective(QuestEventType.STOCKPILE_USED, "deposit", "Contribute useful supplies to the physical storehouse.")), 365));
        register(new QuestDefinition("the_working_hands", "The Work of Many Hands",
                "Spend time in an inhabited settlement and witness different specialists at the places where their work is done.", List.of(
                objective(QuestEventType.SETTLEMENT_SURVEYED, "*", "Survey a settlement's physical facilities."),
                objective(QuestEventType.WORK_ORDER_COMPLETED, "craftsperson", "Witness a craftsperson at a working station."),
                objective(QuestEventType.WORK_ORDER_COMPLETED, "stoneworker", "Witness a stoneworker at a working station."),
                objective(QuestEventType.WORK_ORDER_COMPLETED, "scholar", "Witness a scholar preserving or studying knowledge."),
                objective(QuestEventType.WORK_ORDER_COMPLETED, "weaver", "Witness a weaver at a working loom.")), 475));
        register(new QuestDefinition("the_caravan_witness", "Witness on the Road",
                "Observe a reserve shipment moving between settlements. Its visible cart is only a marker; the saved shipment record remains the source of truth for its cargo.", List.of(
                objective(QuestEventType.CARAVAN_WITNESSED, "*", "Witness a visible caravan marker within a settlement route.")), 260));
        register(new QuestDefinition("the_resident_workday", "A Resident Workday",
                "Spend time near a settlement and observe the people whose work keeps its ordinary routines moving.", List.of(
                objective(QuestEventType.SETTLEMENT_SURVEYED, "*", "Survey a settlement's active facilities."),
                objective(QuestEventType.CROP_HARVESTED, "*", "Witness a grower complete a harvest."),
                objective(QuestEventType.HERB_GATHERED, "*", "Witness a herbalist gather a resource."),
                objective(QuestEventType.OBSERVATION, "*", "Observe the settlement after its work is done.")), 390));
        register(new QuestDefinition("the_resident_workshop", "The Resident Workshop",
                "Observe a real production batch: a Builder must consume the required materials and leave the finished item in a settlement barrel.", List.of(
                objective(QuestEventType.ITEM_PRODUCED, "*", "Witness a Builder complete a physical production batch."),
                objective(QuestEventType.ITEM_PRODUCED, "*", "Return and witness a second input-consuming work order."),
                objective(QuestEventType.ITEM_PRODUCED, "*", "Record a third finished good from the settlement workshop.")), 520));
        register(new QuestDefinition("the_registered_storehouse", "The Registered Storehouse",
                "Extend a settlement's stores deliberately. Only the barrel you register becomes civic property; neighbouring containers remain private.", List.of(
                objective(QuestEventType.STOCKPILE_REGISTERED, "barrel", "Register one additional settlement barrel."),
                objective(QuestEventType.STOCKPILE_USED, "deposit", "Deposit a measured amount of useful supplies."),
                objective(QuestEventType.STOCKPILE_USED, "withdraw", "Withdraw supplies from the registered settlement stores.")), 460));
        register(new QuestDefinition("the_stockpile_auditor", "The Stockpile Auditor",
                "Inspect a settlement's designated barrels after they have changed. A current snapshot must be based on loaded containers, never an assumption about an unloaded chunk.", List.of(
                objective(QuestEventType.STOCKPILE_REGISTERED, "barrel", "Register a barrel with the settlement's consent."),
                objective(QuestEventType.STOCKPILE_AUDITED, "changed", "Witness a physical stockpile snapshot change."),
                objective(QuestEventType.SETTLEMENT_SURVEYED, "*", "Review the settlement's updated infrastructure survey.")), 485));
        register(new QuestDefinition("the_scouts_bundle", "The Scout's Bundle",
                "Help the settlement prepare practical supplies for safe travel and signalling.", List.of(
                objective(QuestEventType.ITEM_PRODUCED, "arrow", "Witness a scout prepare arrows from real ingredients."),
                objective(QuestEventType.ITEM_PRODUCED, "white_banner", "Witness an envoy prepare a signal banner."),
                objective(QuestEventType.CARAVAN_WITNESSED, "*", "Observe a shipment route marker.")), 390));
        register(new QuestDefinition("the_scholars_compass", "The Scholar's Compass",
                "Follow the work of scholars and cartographers as they prepare tools for careful travel.", List.of(
                objective(QuestEventType.ITEM_PRODUCED, "compass", "Witness a scholar craft a compass from iron and redstone."),
                objective(QuestEventType.ITEM_PRODUCED, "map", "Witness a cartographer prepare a map."),
                objective(QuestEventType.DISCOVERY, "ancient_marker", "Record a marker discovered on a mapped route.")), 415));
        register(new QuestDefinition("the_traders_reserve", "The Trader's Reserve",
                "Study the difference between a useful trade good and the materials required to produce it.", List.of(
                objective(QuestEventType.ITEM_PRODUCED, "golden_apple", "Witness a trader use real stored materials to prepare a luxury good."),
                objective(QuestEventType.TRADE, "*", "Complete a fair market exchange."),
                objective(QuestEventType.STOCKPILE_AUDITED, "changed", "Observe the physical stores after a transaction.")), 440));
        register(new QuestDefinition("the_cartographers_second_map", "The Cartographer's Second Map",
                "Compare a route marker with the terrain that has actually been inspected. Unknown ground must remain unknown until it can be safely surveyed.", List.of(
                objective(QuestEventType.CARAVAN_WITNESSED, "*", "Witness a caravan route marker."),
                objective(QuestEventType.SETTLEMENT_SURVEYED, "*", "Survey the facilities of a settlement on the route."),
                objective(QuestEventType.DISCOVERY, "ancient_marker", "Record a marker that helps clarify the route.")), 470));
        register(new QuestDefinition("the_archive_keeps_both", "The Archive Keeps Both",
                "Preserve conflicting records with their sources instead of forcing a false agreement.", List.of(
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Study a memory anchor."),
                objective(QuestEventType.CODED_NOTE, "*", "Decode a written account."),
                objective(QuestEventType.MEETING_OBSERVED, "*", "Witness a discussion between residents.")), 455));
        register(new QuestDefinition("the_fields_after_rain", "The Fields After Rain",
                "Observe the field after a regional event and help the settlement protect its next growing cycle.", List.of(
                objective(QuestEventType.WORLD_EVENT, "*", "Witness a regional event."),
                objective(QuestEventType.CROP_HARVESTED, "wheat", "Witness a mature wheat harvest."),
                objective(QuestEventType.HERB_GATHERED, "sweet_berry_bush", "Witness a careful berry harvest.")), 420));
        register(new QuestDefinition("the_council_rotates", "The Council Rotates",
                "A fair meeting shares responsibility and makes room for people who are not usually heard.", List.of(
                objective(QuestEventType.MEETING_OBSERVED, "*", "Observe a Builder meeting."),
                objective(QuestEventType.DIPLOMACY, "positive", "Support a constructive agreement."),
                objective(QuestEventType.OBSERVATION, "*", "Record what changed after the meeting.")), 435));
        register(new QuestDefinition("the_guest_is_free", "The Guest Is Free",
                "Help a travelling household while respecting its privacy and freedom to choose its next step.", List.of(
                objective(QuestEventType.FAMILY_MET, "*", "Meet a Builder household."),
                objective(QuestEventType.BUILDER_HELP, "*", "Complete a practical task for a Builder."),
                objective(QuestEventType.GIFT_EXCHANGED, "*", "Complete a voluntary exchange.")), 430));
        register(new QuestDefinition("the_last_rung", "The Last Rung",
                "Inspect a shared structure and help make its future maintenance possible.", List.of(
                objective(QuestEventType.STRUCTURE_CONTRIBUTION, "*", "Contribute to a structure."),
                objective(QuestEventType.PROPERTY_RESTORED, "*", "Witness a restored property."),
                objective(QuestEventType.SETTLEMENT_SURVEYED, "*", "Survey the completed facilities.")), 470));
        register(new QuestDefinition("the_quiet_return", "The Quiet Return",
                "A rescued resident decides how and when to rejoin their community.", List.of(
                objective(QuestEventType.BUILDER_RESCUE, "*", "Help rescue a Builder."),
                objective(QuestEventType.FAMILY_MET, "*", "Meet the household after the rescue."),
                objective(QuestEventType.MEETING_OBSERVED, "*", "Witness a gathering when the resident is ready.")), 445));
        register(new QuestDefinition("the_language_between_homes", "The Language Between Homes",
                "Learn how expressions change as they travel between households and settlements.", List.of(
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Study a memory anchor."),
                objective(QuestEventType.LANGUAGE_LEARNED, "*", "Learn a new phrase."),
                objective(QuestEventType.CODED_NOTE, "*", "Decode a note that uses the phrase.")), 460));
        register(new QuestDefinition("the_resident_work_record", "The Resident Work Record",
                "Observe production as a real exchange of ingredients, labour and finished goods.", List.of(
                objective(QuestEventType.ITEM_PRODUCED, "*", "Witness a completed production batch."),
                objective(QuestEventType.STOCKPILE_AUDITED, "changed", "Observe a changed stockpile snapshot."),
                objective(QuestEventType.WORK_ORDER_COMPLETED, "*", "Witness a resident work order.")), 500));
        register(new QuestDefinition("the_second_storehouse", "The Second Storehouse",
                "Extend a settlement's physical stores without claiming containers that their owners did not offer.", List.of(
                objective(QuestEventType.STOCKPILE_REGISTERED, "barrel", "Register a barrel for civic use."),
                objective(QuestEventType.STOCKPILE_USED, "deposit", "Deposit useful supplies."),
                objective(QuestEventType.STOCKPILE_AUDITED, "changed", "Witness the resulting inventory change.")), 480));
        register(new QuestDefinition("the_trial_without_force", "The Trial Without Force",
                "Learn from an encounter that can be resolved without defeating its opponent.", List.of(
                objective(QuestEventType.BOSS_RESOLVED, "noncombat", "Resolve an encounter peacefully."),
                objective(QuestEventType.OBSERVATION, "*", "Reflect on the encounter afterwards."),
                objective(QuestEventType.DIPLOMACY, "positive", "Carry the lesson into a constructive exchange.")), 525));
        register(new QuestDefinition("the_watch_answers", "The Watch Answers",
                "Help distant households coordinate warnings and practical support during regional change.", List.of(
                objective(QuestEventType.WORLD_EVENT, "*", "Witness a world event."),
                objective(QuestEventType.CAMP_SUPPLIED, "*", "Supply a travelling camp."),
                objective(QuestEventType.BUILDER_HELP, "*", "Help a resident prepare for the next journey.")), 465));
        register(new QuestDefinition("the_meeting_continues", "The Meeting Continues",
                "Bring together evidence, relationships and practical work without claiming that one gathering answers every question.", List.of(
                objective(QuestEventType.DISCOVERY, "*", "Record a new discovery."),
                objective(QuestEventType.BUILDER_CONTACT, "*", "Speak with an ancient Builder."),
                objective(QuestEventType.MEETING_OBSERVED, "*", "Witness a gathering."),
                objective(QuestEventType.STRUCTURE_CONTRIBUTION, "*", "Contribute to a lasting shared project.")), 560));
        register(new QuestDefinition("the_route_ledger", "The Route Ledger",
                "Compare a moving route marker with the ground that has actually been observed. A route is a record of safe knowledge, not a promise that unknown terrain is clear.", List.of(
                objective(QuestEventType.CARAVAN_WITNESSED, "*", "Witness a caravan route marker."),
                objective(QuestEventType.SETTLEMENT_SURVEYED, "*", "Survey a settlement that depends on the route."),
                objective(QuestEventType.DISCOVERY, "ancient_marker", "Record a marker that helps clarify the passage.")), 510));
        register(new QuestDefinition("the_careful_store", "The Careful Store",
                "Extend a settlement's physical stores and verify their contents without treating unloaded containers as empty.", List.of(
                objective(QuestEventType.STOCKPILE_REGISTERED, "barrel", "Register a barrel for civic use."),
                objective(QuestEventType.STOCKPILE_AUDITED, "changed", "Witness a complete physical stock change."),
                objective(QuestEventType.STOCKPILE_USED, "withdraw", "Withdraw supplies for a real need.")), 525));
        register(new QuestDefinition("the_workday_accounts", "The Workday Accounts",
                "Follow the full path from resident labour through ingredients, finished goods and a current stockpile observation.", List.of(
                objective(QuestEventType.WORK_ORDER_COMPLETED, "*", "Witness a resident work order."),
                objective(QuestEventType.ITEM_PRODUCED, "*", "Witness a finished production batch."),
                objective(QuestEventType.STOCKPILE_AUDITED, "changed", "Observe the resulting stockpile change.")), 545));
        register(new QuestDefinition("the_archive_of_uncertainty", "The Archive of Uncertainty",
                "Keep evidence, interpretations and unanswered questions distinct while studying a difficult record.", List.of(
                objective(QuestEventType.CODED_NOTE, "*", "Decode a written fragment."),
                objective(QuestEventType.PUZZLE, "*", "Solve a related puzzle."),
                objective(QuestEventType.RESEARCH, "*", "Record further research.")), 535));
        register(new QuestDefinition("the_rotating_council", "The Rotating Council",
                "Help a council share responsibility, address rivalry and record agreements that can be reviewed later.", List.of(
                objective(QuestEventType.MEETING_OBSERVED, "*", "Witness a resident meeting."),
                objective(QuestEventType.DIPLOMACY, "positive", "Support a constructive agreement."),
                objective(QuestEventType.RIVALRY_WITNESSED, "*", "Understand a rivalry without escalating it.")), 550));
        register(new QuestDefinition("the_second_witness", "The Second Witness",
                "Support a rescued resident after the immediate danger has passed, while respecting the household's privacy and choices.", List.of(
                objective(QuestEventType.BUILDER_RESCUE, "*", "Help rescue a Builder."),
                objective(QuestEventType.FAMILY_MET, "*", "Meet the resident's household."),
                objective(QuestEventType.GIFT_EXCHANGED, "*", "Complete a voluntary exchange.")), 560));
        register(new QuestDefinition("the_trial_afterwards", "The Trial Afterwards",
                "An encounter may end without a final blow, but recovery, reflection and trust still require work.", List.of(
                objective(QuestEventType.BOSS_RESOLVED, "noncombat", "Resolve an encounter peacefully."),
                objective(QuestEventType.OBSERVATION, "*", "Record what changed afterwards."),
                objective(QuestEventType.BUILDER_HELP, "*", "Complete a practical act of help.")), 570));
        register(new QuestDefinition("the_open_horizon", "The Open Horizon",
                "Bring discoveries, Builder relationships and durable shared work together before the final gathering.", List.of(
                objective(QuestEventType.DISCOVERY, "*", "Record a discovery."),
                objective(QuestEventType.BUILDER_CONTACT, "*", "Speak with an Ancient Builder."),
                objective(QuestEventType.STRUCTURE_CONTRIBUTION, "*", "Contribute to a lasting structure.")), 600));
        register(new QuestDefinition("the_first_physical_delivery", "The First Physical Delivery",
                "Move real goods between two settlements and complete the handoff at the receiving stockpile.", List.of(
                objective(QuestEventType.CARGO_DELIVERED, "*", "Deliver an actual chest-minecart cargo shipment."),
                objective(QuestEventType.STOCKPILE_AUDITED, "changed", "Observe the receiving stockpile after delivery.")), 625));
        register(new QuestDefinition("the_long_road_courier", "The Long-Road Courier",
                "Carry useful materials to another settlement and ensure the receiving store can accept the full shipment.", List.of(
                objective(QuestEventType.CARGO_DELIVERED, "*", "Complete a physical cargo delivery."),
                objective(QuestEventType.CARGO_DELIVERED, "*", "Complete a second physical cargo delivery."),
                objective(QuestEventType.TRADE, "*", "Complete a fair exchange with a settlement.")), 700));
        register(new QuestDefinition("the_storehouse_between_us", "The Storehouse Between Us",
                "Connect settlements through real items, honest records and witnessed agreements.", List.of(
                objective(QuestEventType.STOCKPILE_REGISTERED, "barrel", "Register a receiving stockpile barrel."),
                objective(QuestEventType.CARGO_DELIVERED, "*", "Deliver physical goods to another settlement."),
                objective(QuestEventType.MEETING_OBSERVED, "*", "Witness a meeting after the delivery.")), 720));

        register(new QuestDefinition("indra_the_first_audience", "The First Audience",
                "Meet Indra, then take time to notice the companion who remains at his side. This account records what you witness, not what you assume.", List.of(
                objective(QuestEventType.BUILDER_CONTACT, "indra", "Speak with Indra."),
                objective(QuestEventType.OBSERVATION, "airavata", "Observe Airavata in person.")), 420));
        register(new QuestDefinition("indra_the_three_realm_trial", "The Three-Realm Trial",
                "Carry your observations across the realms and test your understanding through careful research.", List.of(
                objective(QuestEventType.DIMENSION, "minecraft:the_nether", "Travel to the Nether."),
                objective(QuestEventType.DIMENSION, "minecraft:the_end", "Travel to the End."),
                objective(QuestEventType.PUZZLE, "*", "Solve an ancient mechanism."),
                objective(QuestEventType.RESEARCH, "*", "Record a piece of ancient research.")), 520));
        register(new QuestDefinition("indra_the_final_measure", "The Final Measure",
                "Bring observation, restraint and knowledge together. Any judgment about the Vajra remains Indra's alone.", List.of(
                objective(QuestEventType.WORLD_EVENT, "*", "Witness and record a rare world event."),
                objective(QuestEventType.MEMORY_ANCHOR, "*", "Study a preserved memory."),
                objective(QuestEventType.DIPLOMACY, "positive", "Resolve a disagreement through a constructive choice.")), 620));
    }

    private QuestCatalog() {}

    private static QuestObjective objective(QuestEventType type, String target, String description) {
        return new QuestObjective(type, target, description);
    }

    private static void register(QuestDefinition definition) {
        DEFINITIONS.put(definition.id(), definition);
    }

    public static Optional<QuestDefinition> find(String id) {
        return Optional.ofNullable(DEFINITIONS.get(id));
    }

    public static List<QuestDefinition> all() {
        return List.copyOf(DEFINITIONS.values());
    }
}
