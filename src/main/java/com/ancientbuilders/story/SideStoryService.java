package com.ancientbuilders.story;

import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.data.model.AdventureJournalEntry;
import com.ancientbuilders.quest.QuestEventType;
import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Locale;

/** Event-triggered, spoiler-protected side narratives with one-time player decisions. */
public final class SideStoryService {
    private static final String RECORD = "side_story";
    private static final String CAMPAIGN = "main_campaign";
    private static final List<SideStory> STORIES = List.of(
            story("ash_and_seed", "Ash and Seed", QuestEventType.CAMP_FORMED, "*",
                    "A travelling household has found a place to rest, but the soil around its shelter is poor and the group cannot agree whether to stay.",
                    choice("cultivate", "Help the residents improve the land.", "care", 2),
                    choice("relocate", "Help them search for a safer place.", "exploration", 2),
                    choice("document", "Record why the camp formed before advising them.", "knowledge", 2)),
            story("the_unfinished_letter", "The Unfinished Letter", QuestEventType.CODED_NOTE, "*",
                    "A coded message ends halfway through a sentence. Its writer left enough context to show that the missing words matter to someone still living.",
                    choice("decode", "Take time to reconstruct the message.", "knowledge", 2),
                    choice("deliver", "Return it to the person it was meant for.", "harmony", 2),
                    choice("preserve", "Keep the fragment safe until its meaning is clear.", "reflection", 2)),
            story("a_small_kindness", "A Small Kindness", QuestEventType.GIFT_EXCHANGED, "*",
                    "A simple gift passes between two residents. Neither asks for payment, but both remember who made the first gesture.",
                    choice("encourage", "Encourage the exchange to continue.", "harmony", 2),
                    choice("reciprocate", "Offer something useful in return.", "care", 2),
                    choice("observe", "Let the gesture remain private.", "reflection", 2)),
            story("the_quiet_path", "The Quiet Path", QuestEventType.OBSERVATION, "*",
                    "A Builder follows the same quiet route for several days. The path avoids the busiest parts of the settlement and passes a place that is rarely visited.",
                    choice("follow", "Trace the route carefully.", "exploration", 2),
                    choice("ask", "Ask the Builder about the routine.", "harmony", 2),
                    choice("leave", "Respect the path without intruding.", "reflection", 2)),
            story("voices_in_stone", "Voices in Stone", QuestEventType.DISCOVERY, "ancient_inscription",
                    "An inscription has been damaged by time. The surviving lines describe a disagreement rather than a victory, and the missing section may change the meaning.",
                    choice("compare", "Compare the inscription with other records.", "knowledge", 3),
                    choice("repair", "Stabilize the stone before studying it further.", "care", 3),
                    choice("question", "Seek someone who remembers the old account.", "harmony", 3)),
            story("the_shared_table", "The Shared Table", QuestEventType.FAMILY_MET, "*",
                    "A household is preparing for a gathering. Its members disagree about which traditions should be kept and which should change with the next generation.",
                    choice("listen", "Hear every generation before responding.", "harmony", 3),
                    choice("record", "Preserve each version of the tradition.", "knowledge", 3),
                    choice("help", "Help with the gathering and leave the decision to them.", "care", 3)),
            story("a_market_in_winter", "A Market in Winter", QuestEventType.TRADE, "*",
                    "A market has fewer goods than usual. The merchants disagree about whether to reserve supplies, raise prices or ask neighbouring settlements for help.",
                    choice("reserve", "Protect essential stores first.", "care", 3),
                    choice("exchange", "Arrange a fair exchange with another community.", "harmony", 3),
                    choice("investigate", "Find out why supplies have fallen.", "knowledge", 3)),
            story("the_old_gesture", "The Old Gesture", QuestEventType.LANGUAGE_LEARNED, "*",
                    "A gesture you have learned is used differently by two Builders. The difference appears small, but each insists that its context matters.",
                    choice("context", "Learn when each form is appropriate.", "knowledge", 3),
                    choice("reconcile", "Help them agree on a shared explanation.", "harmony", 3),
                    choice("remember", "Preserve both meanings without forcing agreement.", "reflection", 3)),
            story("the_weight_of_stone", "The Weight of Stone", QuestEventType.MEMORY_ANCHOR, "*",
                    "A memory anchor preserves a moment from a time when the settlement was divided. The record is personal, and reading it carelessly could reopen an old wound.",
                    choice("guard", "Protect the memory from misuse.", "care", 3),
                    choice("understand", "Study the history behind the disagreement.", "knowledge", 3),
                    choice("forgive", "Look for a way the living can move forward.", "harmony", 3)),
            story("a_difficult_boundary", "A Difficult Boundary", QuestEventType.DIPLOMACY, "*",
                    "Two communities have drawn different boundaries around a shared resource. Their claims are both rooted in history, but the current shortage makes delay costly.",
                    choice("mediate", "Seek a mutually accepted boundary.", "harmony", 4),
                    choice("protect", "Prioritize those at immediate risk.", "care", 4),
                    choice("evidence", "Gather records before accepting either claim.", "knowledge", 4)),
            story("the_returning_errand", "The Returning Errand", QuestEventType.ERRAND_DELIVERED, "*",
                    "A message has reached its recipient. The reply is shorter than expected, but the recipient asks that the return journey be made with care.",
                    choice("return", "Carry the reply personally.", "care", 2),
                    choice("entrust", "Ask a trusted resident to deliver it.", "harmony", 2),
                    choice("archive", "Preserve the exchange for later generations.", "knowledge", 2)),
            story("after_the_trial", "After the Trial", QuestEventType.BOSS_RESOLVED, "noncombat",
                    "The encounter has ended without a final blow. The quiet afterwards feels more difficult than the challenge itself; those who watched are waiting to understand what this resolution means.",
                    choice("explain", "Explain the reasoning behind your choice.", "knowledge", 4),
                    choice("reconcile", "Give the affected communities time to speak.", "harmony", 4),
                    choice("protect", "Make sure no one is left vulnerable afterwards.", "care", 4))
            ,story("the_unexpected_rescue", "The Unexpected Rescue", QuestEventType.BUILDER_RESCUE, "*",
                    "Someone who rarely asks for help has accepted it. The rescued Builder is grateful, but uneasy about what the event will mean for their independence.",
                    choice("reassure", "Offer help without demanding anything in return.", "care", 4),
                    choice("listen", "Ask what kind of support would feel respectful.", "harmony", 4),
                    choice("record", "Preserve the account so the choice is not forgotten.", "reflection", 3)),
            story("the_two_watchfires", "The Two Watchfires", QuestEventType.RIVALRY_WITNESSED, "*",
                    "Two residents keep separate watchfires on the edge of the same settlement. Neither will explain the disagreement in full, and both insist that the other began it.",
                    choice("mediate", "Invite them to speak without interruption.", "harmony", 4),
                    choice("investigate", "Compare the history each one remembers.", "knowledge", 4),
                    choice("respect", "Allow distance until both are ready.", "reflection", 3)),
            story("the_place_rebuilt", "The Place Rebuilt", QuestEventType.PROPERTY_RESTORED, "*",
                    "A restored place has begun to attract ordinary use again. Its future depends less on the walls than on whether people feel that it belongs to them.",
                    choice("invite", "Invite the wider community to shape its use.", "harmony", 4),
                    choice("preserve", "Protect the original character of the site.", "knowledge", 4),
                    choice("shelter", "Make it useful to those who need safety first.", "care", 4)),
            story("the_materials_between_us", "The Materials Between Us", QuestEventType.STRUCTURE_CONTRIBUTION, "*",
                    "A shared project has received more materials than expected. The contributors disagree about whether the surplus should be saved, shared or used to finish the work sooner.",
                    choice("share", "Distribute what is not immediately needed.", "care", 3),
                    choice("finish", "Complete the public project first.", "resolve", 3),
                    choice("reserve", "Keep a transparent reserve for future repairs.", "knowledge", 3)),
            story("the_new_arrival", "The New Arrival", QuestEventType.SETTLEMENT_DISCOVERED, "*",
                    "A settlement has been found beyond the paths you know. Its inhabitants are cautious, not hostile; they have learned that strangers often misunderstand their customs.",
                    choice("observe", "Learn the local routine before approaching.", "reflection", 3),
                    choice("introduce", "Offer a small, respectful introduction.", "harmony", 3),
                    choice("trade", "Ask whether a fair exchange would be welcome.", "exploration", 3)),
            story("the_first_researcher", "The First Researcher", QuestEventType.RESEARCH, "*",
                    "A research note contains a result that contradicts an accepted account. The author has marked the page as provisional and asks that no conclusion be announced too soon.",
                    choice("replicate", "Repeat the observation before accepting it.", "knowledge", 4),
                    choice("publish", "Share the uncertainty with other researchers.", "harmony", 3),
                    choice("protect", "Keep the fragile source safe while it is reviewed.", "care", 3)),
            story("the_second_errand", "The Second Errand", QuestEventType.ERRAND_ACCEPTED, "*",
                    "A message arrives with a request that seems simple, but its recipient has moved on. The sender has left a second instruction in case the original plan no longer makes sense.",
                    choice("trace", "Find the intended recipient first.", "exploration", 3),
                    choice("clarify", "Return to the sender for context.", "knowledge", 3),
                    choice("entrust", "Ask a trusted intermediary to help.", "harmony", 3)),
            story("the_hidden_council", "The Hidden Council", QuestEventType.MEETING_OBSERVED, "spied",
                    "You have witnessed a private discussion from a distance. The conversation was not meant for you, and what you heard is incomplete without the reasons behind it.",
                    choice("withdraw", "Leave without using what you overheard.", "reflection", 4),
                    choice("ask", "Tell a trusted participant what you witnessed and ask for context.", "harmony", 3),
                    choice("compare", "Seek independent records before drawing conclusions.", "knowledge", 4)),
            story("the_wild_weather", "When the Weather Turns", QuestEventType.WORLD_EVENT, "*",
                    "A rare disturbance has changed the way people travel and work. Some residents treat it as a warning; others insist that the event is natural and should not be given a story it does not deserve.",
                    choice("prepare", "Help residents prepare for practical consequences.", "care", 4),
                    choice("study", "Record the event and compare it with earlier accounts.", "knowledge", 4),
                    choice("listen", "Ask different residents what they believe it means.", "harmony", 3)),
            story("the_marker_keeper", "The Marker Keeper", QuestEventType.DISCOVERY, "ancient_marker",
                    "A marker has been placed where no path seems to lead. Its position may be a message, a memorial or simply a practical sign left by someone who expected another traveller.",
                    choice("map", "Record its position and nearby terrain.", "exploration", 3),
                    choice("decode", "Compare its shape with known inscriptions.", "knowledge", 3),
                    choice("wait", "Return later to see whether someone uses it.", "reflection", 3)),
            story("the_last_word", "The Last Word", QuestEventType.BOSS_VARIANT, "*",
                    "The outcome of a trial has become part of the settlement's public memory. Different witnesses remember different details, and the version that spreads first may shape how future travellers are treated.",
                    choice("clarify", "Preserve the most reliable account, including uncertainty.", "knowledge", 5),
                    choice("protect", "Prevent the story from putting witnesses at risk.", "care", 4),
                    choice("reconcile", "Make room for several accounts to coexist.", "harmony", 5))
,
            story("the_shared_larder", "The Shared Larder", QuestEventType.CAMP_SUPPLIED, "*",
                    "A travelling camp has received enough supplies to continue its journey. The residents now disagree about whether to keep a reserve, share with a nearby group or carry less and travel faster.",
                    choice("reserve", "Keep a measured emergency reserve.", "care", 3),
                    choice("share", "Offer a portion to the nearby group.", "harmony", 3),
                    choice("travel", "Reduce the load and move while the path is safe.", "exploration", 3)),
            story("the_pillar_of_names", "The Pillar of Names", QuestEventType.MEMORY_ANCHOR, "*",
                    "A memory anchor has begun preserving fragments that do not agree on every detail. Some residents want a single inscription; others insist that uncertainty belongs in the record too.",
                    choice("many", "Preserve every account with its source.", "knowledge", 4),
                    choice("quiet", "Protect private memories from public display.", "care", 4),
                    choice("compare", "Invite the witnesses to annotate the differences.", "harmony", 4)),
            story("the_unfinished_route", "The Unfinished Route", QuestEventType.ERRAND_DELIVERED, "*",
                    "A completed errand has exposed a gap in the route network. The shortest path is not always the safest, and the people who depend on the route disagree about what should be repaired first.",
                    choice("safe", "Prioritise safer paths for vulnerable travellers.", "care", 4),
                    choice("map", "Survey the whole route before spending resources.", "knowledge", 4),
                    choice("connect", "Let neighbouring settlements coordinate the work.", "harmony", 4)),
            story("the_language_between", "The Language Between", QuestEventType.LANGUAGE_LEARNED, "*",
                    "A newly understood phrase carries several meanings depending on who speaks it. A literal translation would be easy, but it may erase the reason the phrase survived.",
                    choice("literal", "Record the literal meaning and its limits.", "knowledge", 3),
                    choice("context", "Ask several speakers how they use it.", "harmony", 4),
                    choice("preserve", "Keep the original phrase beside every translation.", "reflection", 4)),
            story("the_house_without_fire", "The House Without Fire", QuestEventType.FAMILY_MET, "*",
                    "A household has changed its routine after a difficult season. The younger members want to travel; the elders want the home kept ready for anyone who returns.",
                    choice("support", "Help the family make a plan together.", "harmony", 4),
                    choice("shelter", "Improve the home as a safe place to return to.", "care", 4),
                    choice("journey", "Help the younger members prepare responsibly.", "exploration", 4)),
            story("the_witness_at_dawn", "The Witness at Dawn", QuestEventType.BUILDER_RESCUE, "*",
                    "A rescued resident remembers the event differently from the people who searched for them. Nobody is necessarily lying; fear and distance have shaped what each person could see.",
                    choice("listen", "Hear the rescued resident without interruption.", "care", 4),
                    choice("compare", "Compare accounts without forcing agreement.", "knowledge", 4),
                    choice("reunite", "Give the household time to recover together.", "harmony", 4)),
            story("watchfires_across_distance", "Watchfires Across Distance", QuestEventType.RIVALRY_WITNESSED, "long_distance",
                    "Two distant groups have continued a rivalry through messengers and old symbols. You have now seen both sides, but neither knows what the other has recently endured.",
                    choice("mediate", "Carry each side's concerns without altering them.", "harmony", 5),
                    choice("verify", "Check the claims against independent records.", "knowledge", 5),
                    choice("wait", "Do not force a meeting before both are ready.", "reflection", 4)),
            story("the_shape_of_a_home", "The Shape of a Home", QuestEventType.STRUCTURE_CONTRIBUTION, "*",
                    "A shared structure is nearly complete. Its builders disagree about whether it should remain a workshop, become a shelter or be adapted for the next generation.",
                    choice("workshop", "Preserve a place for craft and teaching.", "knowledge", 4),
                    choice("shelter", "Make the building useful during dangerous seasons.", "care", 4),
                    choice("shared", "Let residents decide its future together.", "harmony", 4)),
            story("a_familiar_voice", "A Familiar Voice", QuestEventType.BUILDER_CONTACT, "*",
                    "A Builder recognises that you have returned, but the conversation begins with a question rather than a greeting. They want to know what you have noticed since your last visit.",
                    choice("listen", "Let the Builder decide what matters today.", "harmony", 3),
                    choice("share", "Describe the places and people you have encountered.", "exploration", 3),
                    choice("remember", "Recall an earlier conversation before moving on.", "reflection", 3)),
            story("the_borrowed_tools", "The Borrowed Tools", QuestEventType.BUILDER_HELP, "*",
                    "A practical task has been completed with help from someone outside the household. The tools have been returned, but the residents disagree about whether the favour should be repaid or simply remembered.",
                    choice("return", "Offer useful help when the other resident needs it.", "care", 3),
                    choice("teach", "Show the household how to do the task themselves.", "knowledge", 3),
                    choice("respect", "Let the original offer remain without obligation.", "reflection", 3)),
            story("the_patient_mechanism", "The Patient Mechanism", QuestEventType.PUZZLE, "ancient_rune_sequence",
                    "A mechanism has opened, but its parts are more delicate than they first appeared. The people nearby disagree about whether to study it, protect it or leave it undisturbed.",
                    choice("study", "Document how the mechanism responds.", "knowledge", 4),
                    choice("protect", "Secure the site before anyone experiments further.", "care", 4),
                    choice("share", "Invite others to examine the result with you.", "harmony", 4)),
            story("the_nether_wayfarer", "A Road Through Embers", QuestEventType.DIMENSION, "minecraft:the_nether",
                    "The first journey into a different realm changes the meaning of distance. A Builder asks what you intend to carry back: a map, a warning or a story.",
                    choice("map", "Record a route that another traveller could follow.", "exploration", 4),
                    choice("warning", "Describe the dangers before anyone follows.", "care", 4),
                    choice("story", "Preserve what the journey felt like to those who made it.", "reflection", 4)),
            story("the_end_wayfarer", "A Quiet Beyond", QuestEventType.DIMENSION, "minecraft:the_end",
                    "A journey has reached a place few residents can describe from experience. The first account is incomplete, and the people listening disagree about what should be recorded first.",
                    choice("landmarks", "Record stable landmarks and safe observations.", "exploration", 4),
                    choice("voices", "Ask how the journey affected the travellers.", "harmony", 4),
                    choice("silence", "Leave room for details that cannot yet be explained.", "reflection", 4)),
            story("the_careful_mechanism", "The Careful Mechanism", QuestEventType.DISCOVERY, "ancient_puzzle",
                    "A marked mechanism has been recorded, but its purpose is not obvious. The people nearby disagree about whether to test it now or preserve the site until more is known.",
                    choice("document", "Record every visible detail before touching it.", "knowledge", 4),
                    choice("secure", "Protect the mechanism from accidental damage.", "care", 4),
                    choice("invite", "Ask another careful observer to study it with you.", "harmony", 4)),
            story("the_fourth_trial_record", "The Fourth Trial Record", QuestEventType.BOSS_VARIANT, "3",
                    "Witnesses disagree about what the fourth trial tested. One account focuses on endurance; another remembers the decisions made before the encounter began.",
                    choice("compare", "Compare the accounts and keep their differences visible.", "knowledge", 5),
                    choice("support", "Help the witnesses discuss the event without blame.", "harmony", 5),
                    choice("protect", "Keep private testimony out of public retellings.", "care", 4)),
            story("the_fifth_trial_record", "The Fifth Trial Record", QuestEventType.BOSS_VARIANT, "4",
                    "A fifth trial has ended, but the settlement is more interested in the choices that followed than in a simple account of victory.",
                    choice("recover", "Help residents recover and return to ordinary routines.", "care", 5),
                    choice("study", "Preserve observations for future travellers.", "knowledge", 5),
                    choice("reconcile", "Invite the different witnesses to speak together.", "harmony", 5)),
            story("the_sixth_trial_record", "The Sixth Trial Record", QuestEventType.BOSS_VARIANT, "5",
                    "The sixth trial has become a turning point in local memory. The people who watched it do not all agree on what should be remembered first.",
                    choice("many_accounts", "Preserve several accounts rather than choosing one too early.", "reflection", 5),
                    choice("care", "Attend to those who were affected by the encounter.", "care", 5),
                    choice("teach", "Share practical lessons without claiming certainty about everything.", "knowledge", 5)),
            story("the_nether_exchange", "An Exchange in Embers", QuestEventType.TRADE, "minecraft:the_nether",
                    "A Nether market has completed an exchange with an unfamiliar traveller. The merchants now debate what information should accompany the goods on the next route.",
                    choice("route", "Record the safest known route with its limits.", "exploration", 4),
                    choice("fairness", "Check that neither side misunderstood the bargain.", "harmony", 4),
                    choice("reserve", "Set aside supplies for travellers in difficulty.", "care", 4)),
            story("the_end_exchange", "The End Exchange", QuestEventType.TRADE, "minecraft:the_end",
                    "A rare market exchange has connected residents who seldom meet. Each side has a different idea of what counts as a useful gift or a fair price.",
                    choice("listen", "Ask each participant what they value before judging the exchange.", "harmony", 4),
                    choice("record", "Document the terms so later traders can compare them.", "knowledge", 4),
                    choice("share", "Offer a practical contribution to the next journey.", "care", 4)),
            story("the_signature_place", "The Signature Place", QuestEventType.STRUCTURE_CONTRIBUTION, "signature_project",
                    "A community project has reached a recognisable stage. Its contributors disagree about which detail should define the place for those who arrive generations later.",
                    choice("craft", "Preserve the skill and craft behind the work.", "knowledge", 5),
                    choice("welcome", "Make the place welcoming to ordinary residents.", "care", 5),
                    choice("shared", "Let contributors choose together what the structure represents.", "harmony", 5)),
            story("the_aftermath_of_courage", "The Aftermath of Courage", QuestEventType.BOSS, "*",
                    "A difficult encounter has ended. The people nearby are not asking for a victory account; they want to know whether the place and its residents will be safe afterwards.",
                    choice("secure", "Help make the area safe before leaving.", "care", 5),
                    choice("record", "Document what can be learned from the encounter.", "knowledge", 5),
                    choice("reassure", "Stay and hear what the witnesses need to say.", "harmony", 5)),
            story("the_first_common_market", "The First Common Market", QuestEventType.TRADE, "minecraft:overworld",
                    "A small market has made its first exchange with a traveller. The sellers disagree about whether a fair market should measure value in scarcity, effort or the needs of the person asking.",
                    choice("fair_price", "Agree on a clear and consistent price.", "harmony", 4),
                    choice("need", "Consider urgent need alongside the value of the goods.", "care", 4),
                    choice("record", "Keep a public record so later traders can compare prices.", "knowledge", 4)),
            story("the_joined_gathering", "The Joined Gathering", QuestEventType.MEETING_OBSERVED, "joined",
                    "You have joined a gathering rather than watching from a distance. Some residents welcome the help; others are unsure how much of their private discussion should become a shared decision.",
                    choice("listen", "Let each participant finish before offering an opinion.", "harmony", 4),
                    choice("practical", "Offer one practical task that the group can accept or refuse.", "care", 4),
                    choice("record", "Ask permission before preserving any part of the discussion.", "knowledge", 4)),
            story("the_craftspersons_note", "The Craftsperson's Note", QuestEventType.STRUCTURE_CONTRIBUTION, "idea",
                    "A Builder has received a design suggestion but has not decided whether it suits the project. The idea is useful only if it respects the people who will live with the result.",
                    choice("adapt", "Adapt the idea with the residents who will use it.", "harmony", 4),
                    choice("test", "Test a small version before committing materials.", "knowledge", 4),
                    choice("decline", "Accept that a good idea may not fit this place.", "reflection", 4)),
            story("the_scholars_reserve", "The Scholars' Reserve", QuestEventType.CAMP_SUPPLIED, "arcane",
                    "A settlement has received rare research materials. The scholars want to use them immediately, while the stewards argue that some should remain available for future emergencies.",
                    choice("study", "Use a measured amount for a carefully recorded study.", "knowledge", 5),
                    choice("reserve", "Keep a transparent reserve for later needs.", "care", 5),
                    choice("share", "Ask neighbouring researchers whether a shared project would help more people.", "harmony", 5)),
            story("the_combat_witnesses", "The Combat Witnesses", QuestEventType.BOSS_RESOLVED, "combat",
                    "The encounter was resolved through combat, but the witnesses disagree about what should happen next. Some want safeguards; others want to understand the choices that led to the danger.",
                    choice("safeguard", "Prioritise practical safety for those nearby.", "care", 5),
                    choice("review", "Review the encounter without turning it into a legend.", "knowledge", 5),
                    choice("reconcile", "Give the witnesses room to discuss their different memories.", "harmony", 5)),
            story("the_account_of_embers", "An Account of Embers", QuestEventType.WORLD_EVENT, "great_gathering",
                    "A rare gathering has brought distant residents together. The first accounts make it sound like a celebration, but people who travelled far to attend have practical concerns as well.",
                    choice("welcome", "Help visitors feel safe and included.", "care", 4),
                    choice("exchange", "Encourage fair exchange between the groups.", "harmony", 4),
                    choice("archive", "Record what each group says it hopes to carry home.", "knowledge", 4))
            ,story("the_working_settlement", "The Working Settlement", QuestEventType.SETTLEMENT_SURVEYED, "*",
                    "A closer look at a settlement has revealed that its daily life depends on more than walls and population. The fields, workshops and shared stores each tell a different part of its history.",
                    choice("restore", "Help maintain the facilities that residents rely on.", "care", 5),
                    choice("record", "Preserve a careful account of how the settlement works.", "knowledge", 5),
                    choice("share", "Encourage neighbouring communities to exchange practical lessons.", "harmony", 5)),
            story("the_ledger_and_the_barrel", "The Ledger and the Barrel", QuestEventType.STOCKPILE_USED, "*",
                    "A resident notices that the physical storehouse and the settlement's wider reserve records are not the same thing. One can be counted by touch; the other depends on promises, routes and careful accounting.",
                    choice("audit", "Keep both records separate and compare them regularly.", "knowledge", 4),
                    choice("share", "Agree on transparent rules for deposits and withdrawals.", "harmony", 4),
                    choice("protect", "Reserve emergency goods for those in immediate need.", "care", 4)),
            story("the_herbalists_harvest", "The Herbalist's Harvest", QuestEventType.HERB_GATHERED, "sweet_berry_bush",
                    "A herbalist has gathered ripe berries and left the bush to grow again. The harvest is modest, but the residents disagree about whether it should be shared immediately or kept for the next journey.",
                    choice("share", "Share the harvest with households that need it today.", "care", 4),
                    choice("reserve", "Keep a small reserve for travellers and difficult days.", "knowledge", 4),
                    choice("exchange", "Offer some to a neighbouring household in friendship.", "harmony", 4)),
            story("the_returning_green", "The Returning Green", QuestEventType.HERB_GATHERED, "*",
                    "A small garden has begun producing again after careful tending. Its keeper says that a useful harvest should never be confused with permission to take everything that grows there.",
                    choice("regrow", "Protect the garden's ability to recover.", "care", 4),
                    choice("teach", "Show another resident how to gather without exhausting the plant.", "knowledge", 4),
                    choice("invite", "Invite the household to decide how the harvest is shared.", "harmony", 4)),
            story("the_first_loaf", "The First Loaf", QuestEventType.ITEM_PRODUCED, "bread",
                    "A craftsperson has turned stored wheat into bread. The ingredients were counted before the work began, and the finished loaf now sits where the whole household can find it.",
                    choice("share", "Share the first batch with residents who need it.", "care", 5),
                    choice("teach", "Ask the craftsperson to teach the process to another resident.", "knowledge", 4),
                    choice("record", "Record the ingredients and the amount produced.", "reflection", 4)),
            story("the_barrel_beyond_the_gate", "The Barrel Beyond the Gate", QuestEventType.STOCKPILE_REGISTERED, "barrel",
                    "A resident has registered a new barrel for the settlement. The nearby chests remain private, and the distinction matters more than the extra space itself.",
                    choice("consent", "Keep ownership explicit and ask before adding another store.", "harmony", 5),
                    choice("audit", "Record the barrel's location and inspect it after changes.", "knowledge", 5),
                    choice("steward", "Use the new space for supplies needed by travelling households.", "care", 5)),
            story("the_mapmaker_at_work", "The Mapmaker at Work", QuestEventType.ITEM_PRODUCED, "map",
                    "A cartographer has used paper and a compass to prepare a map. The work is ordinary, but the settlement now has another record of the ground around it.",
                    choice("correct", "Invite local guides to correct what the map cannot show.", "harmony", 5),
                    choice("verify", "Compare the map with routes that have actually been travelled.", "knowledge", 5),
                    choice("protect", "Mark safe resting places for those travelling alone.", "care", 5)),
            story("the_stoneworkers_measure", "The Stoneworker's Measure", QuestEventType.ITEM_PRODUCED, "stone_bricks",
                    "A stoneworker has cut a measured piece from the settlement's stored stone. The finished blocks are useful, but the remaining stock must still meet the next repair request.",
                    choice("reserve", "Keep enough stone aside for emergency repairs.", "care", 5),
                    choice("plan", "Plan future work around the stock that remains.", "knowledge", 5),
                    choice("consult", "Let residents decide which shared project comes first.", "harmony", 5)),
            story("the_archive_quill", "The Archive Quill", QuestEventType.ITEM_PRODUCED, "writable_book",
                    "An archivist has prepared a book and quill from materials in the shared storehouse. It is blank for now; the person who writes in it will decide what deserves to be remembered.",
                    choice("permission", "Ask whose account may be preserved before writing.", "care", 5),
                    choice("sources", "Leave room to record evidence and uncertainty separately.", "knowledge", 5),
                    choice("voices", "Invite several residents to contribute their own words.", "harmony", 5)),
            story("the_sentinel_supply", "The Sentinel's Supply", QuestEventType.ITEM_PRODUCED, "iron_bars",
                    "A sentinel has converted stored iron into protective bars. The settlement can reinforce a vulnerable opening, but the work should not turn every shared space into a locked one.",
                    choice("protect", "Reinforce places where residents face real danger.", "care", 5),
                    choice("review", "Review the design so protection remains proportionate.", "reflection", 5),
                    choice("include", "Ask residents who use the space what would make them feel safe.", "harmony", 5)),
            story("the_stockpile_after_change", "The Stockpile After Change", QuestEventType.STOCKPILE_AUDITED, "changed",
                    "A barrel has changed since the previous observation. The new snapshot is useful, but the residents know that a record is only trustworthy when its limits are clear.",
                    choice("verify", "Inspect the containers before accepting the new total.", "knowledge", 6),
                    choice("respect", "Keep the registered ownership boundaries unchanged.", "harmony", 6),
                    choice("reserve", "Set aside a measured amount for households in need.", "care", 6)),
            story("the_scouts_flight", "The Scout's Flight", QuestEventType.ITEM_PRODUCED, "arrow",
                    "A scout has prepared arrows from flint, sticks and feathers. The bundle is meant for a journey, but the residents disagree about how much equipment a safe traveller should carry.",
                    choice("light", "Carry only what the journey requires.", "reflection", 5),
                    choice("share", "Keep a few supplies ready for another traveller.", "care", 5),
                    choice("teach", "Show another resident how to prepare the bundle.", "knowledge", 5)),
            story("the_scholars_direction", "The Scholar's Direction", QuestEventType.ITEM_PRODUCED, "compass",
                    "A scholar has made a compass from iron and redstone. It points reliably, but it cannot decide where its holder ought to go.",
                    choice("map", "Use it to verify a route that has been travelled.", "knowledge", 5),
                    choice("guide", "Offer it to someone who is travelling alone.", "care", 5),
                    choice("compare", "Compare its readings with the observations of other travellers.", "exploration", 5)),
            story("the_envoys_signal", "The Envoy's Signal", QuestEventType.ITEM_PRODUCED, "white_banner",
                    "An envoy has prepared a plain banner from wool and a stick. Its purpose is not to claim a place, but to make a meeting easier to recognise from a distance.",
                    choice("welcome", "Use it to mark a neutral meeting place.", "harmony", 5),
                    choice("consent", "Ask the neighbouring community before displaying it.", "care", 5),
                    choice("record", "Document when and why the signal is used.", "knowledge", 5)),
            story("the_traders_reserve", "The Trader's Reserve", QuestEventType.ITEM_PRODUCED, "golden_apple",
                    "A trader has used an apple and stored gold to prepare a rare good. Its value is high, but the ingredients could have served several other needs.",
                    choice("trade", "Exchange it only at a price both sides accept.", "harmony", 6),
                    choice("need", "Reserve it for a household facing a difficult journey.", "care", 6),
                    choice("account", "Record the full material cost before valuing the output.", "knowledge", 6)),
            story("the_weavers_return", "The Weaver's Return", QuestEventType.ITEM_PRODUCED, "white_carpet",
                    "A weaver has turned two pieces of wool into three carpets. The finished work is ordinary, but it makes a cold room more welcoming without using more material than necessary.",
                    choice("comfort", "Give the first carpets to residents who need a warmer home.", "care", 5),
                    choice("teach", "Pass the technique to another craftworker.", "knowledge", 5),
                    choice("share", "Let the households decide where the carpets will be used.", "harmony", 5)),
            story("the_detour_witness", "The Detour Witness", QuestEventType.CARAVAN_WITNESSED, "*",
                    "A traveller has watched a shipment marker pass through the settlement. The route record is useful, but the people waiting for supplies care more about honest uncertainty than a confident estimate.",
                    choice("inform", "Share the latest route status without promising an exact arrival.", "knowledge", 5),
                    choice("prepare", "Help households plan for a possible delay.", "care", 5),
                    choice("adapt", "Review the route with the communities it connects.", "harmony", 5)),
            story("the_shared_workbench", "The Shared Workbench", QuestEventType.WORK_ORDER_COMPLETED, "*",
                    "Several occupations have used the same workshop at different times. The schedule works only because each resident leaves the station ready for the next person.",
                    choice("schedule", "Agree on a clear shared timetable.", "harmony", 5),
                    choice("maintain", "Set aside time for repairs and rest.", "care", 5),
                    choice("record", "Keep an open record of inputs and finished goods.", "knowledge", 5)),
            story("the_stone_remembers", "The Stone Remembers", QuestEventType.PROPERTY_RESTORED, "*",
                    "A repaired wall carries marks from several periods of use. The newest stones do not erase the older work, and the residents disagree about whether the repair should look new or preserve its visible history.",
                    choice("preserve", "Keep the older marks where they remain safe.", "reflection", 4),
                    choice("repair", "Make the structure reliable before making it beautiful.", "care", 4),
                    choice("record", "Document the repair so future builders can understand it.", "knowledge", 4)),
            story("the_route_under_rain", "The Route Under Rain", QuestEventType.CARAVAN_WITNESSED, "*",
                    "A caravan marker appears near a path where rain has changed the ground. The residents do not mistake a visible route for proof that every part of the journey is safe.",
                    choice("wait", "Delay travel until the uncertain ground can be checked.", "care", 4),
                    choice("survey", "Record only the terrain that has actually been observed.", "knowledge", 4),
                    choice("notify", "Warn neighbouring settlements before they plan around the route.", "harmony", 4)),
            story("the_hands_that_measure", "The Hands That Measure", QuestEventType.ITEM_PRODUCED, "*",
                    "A finished item is placed beside the materials that were used to make it. A young resident asks why the archive records the output more clearly than the time and resources spent producing it.",
                    choice("inputs", "Record every input as carefully as the finished good.", "knowledge", 5),
                    choice("workers", "Remember the people who maintain the workshop.", "care", 5),
                    choice("limits", "Agree on production limits before stores become scarce.", "harmony", 5)),
            story("the_unclaimed_table", "The Unclaimed Table", QuestEventType.MEETING_OBSERVED, "*",
                    "A meeting place has no assigned seat for its most important speaker. The arrangement is deliberate: people are expected to share the work of listening rather than wait for one person to direct every conversation.",
                    choice("rotate", "Rotate the responsibility for guiding the meeting.", "harmony", 5),
                    choice("listen", "Make space for those who rarely speak first.", "care", 5),
                    choice("minutes", "Keep concise notes that can be corrected later.", "knowledge", 5)),
            story("a_note_from_the_fields", "A Note from the Fields", QuestEventType.CROP_HARVESTED, "wheat",
                    "A grower leaves a short note beside a replanted field. It records the harvest that was taken and the crop left to grow, because the next season matters as much as the present store.",
                    choice("season", "Protect the next growing cycle.", "care", 4),
                    choice("share", "Share the harvest fairly among nearby households.", "harmony", 4),
                    choice("measure", "Record yields over several seasons before changing the field.", "knowledge", 4)),
            story("the_aftercare_of_fire", "The Aftercare of Fire", QuestEventType.WORLD_EVENT, "*",
                    "After a regional event has passed, the visible damage is only part of the work. Residents still need clean water, safe shelter and time to decide what should be rebuilt first.",
                    choice("shelter", "Restore places where people can safely rest.", "care", 5),
                    choice("listen", "Ask affected households what they need before rebuilding.", "harmony", 5),
                    choice("record", "Preserve a practical account of what failed and why.", "knowledge", 5)),
            story("two_accounts_one_name", "Two Accounts, One Name", QuestEventType.MEMORY_ANCHOR, "*",
                    "A memory anchor preserves two descriptions of the same person. The details differ, but both accounts identify someone whose ordinary work mattered to the people around them.",
                    choice("both", "Keep both descriptions with their separate sources.", "knowledge", 5),
                    choice("private", "Ask permission before sharing personal details.", "care", 5),
                    choice("compare", "Invite the witnesses to discuss the differences.", "harmony", 5)),
            story("the_guest_rights", "The Guest's Rights", QuestEventType.FAMILY_MET, "*",
                    "A travelling household has been welcomed, but one member worries that accepting help will create a debt they cannot repay. The hosts must explain that hospitality is not ownership and does not remove a guest's right to leave.",
                    choice("choice", "Make the guest's freedom to leave explicit.", "care", 5),
                    choice("exchange", "Offer a fair exchange only if the guests choose it.", "harmony", 5),
                    choice("record", "Write down the terms so neither side must guess.", "knowledge", 5)),
            story("the_last_rung", "The Last Rung", QuestEventType.STRUCTURE_CONTRIBUTION, "*",
                    "A shared structure is nearly complete, but the final task is not the most visible one. Someone must inspect its supports, test its access and make sure that future repairs can be carried out safely.",
                    choice("inspect", "Check the structure before declaring it finished.", "knowledge", 5),
                    choice("access", "Make sure every intended resident can use it.", "care", 5),
                    choice("maintain", "Create a shared maintenance rota.", "harmony", 5)),
            story("the_quiet_escort", "The Quiet Escort", QuestEventType.BUILDER_RESCUE, "*",
                    "A rescued Builder asks not to be taken directly into a crowded gathering. The people waiting nearby meant well, but recovery also requires the freedom to choose when to speak and whom to meet.",
                    choice("quiet", "Give the resident time and a calm place to recover.", "care", 5),
                    choice("choice", "Let the resident decide who should be informed.", "harmony", 5),
                    choice("record", "Preserve only the details they agree to share.", "knowledge", 5)),
            story("the_shared_language", "The Shared Language", QuestEventType.LANGUAGE_LEARNED, "*",
                    "A phrase once used by one household has become familiar across several settlements. Its meaning has changed slightly as people adopted it, and the original speakers want that history to remain visible.",
                    choice("origin", "Preserve the earliest known use beside later meanings.", "knowledge", 5),
                    choice("usage", "Let each community describe how it uses the phrase.", "harmony", 5),
                    choice("respect", "Avoid turning a shared phrase into a test of belonging.", "care", 5)),
            story("the_trial_of_patience", "The Trial of Patience", QuestEventType.BOSS_RESOLVED, "noncombat",
                    "A difficult encounter has ended without a final blow. Some witnesses call the result incomplete; others recognise that the purpose of a trial can be to reveal a different response to danger.",
                    choice("record", "Preserve the steps that made a peaceful outcome possible.", "knowledge", 5),
                    choice("protect", "Check that those involved have time to recover.", "care", 5),
                    choice("teach", "Share the lesson without claiming every conflict will end the same way.", "harmony", 5)),
            story("the_marker_and_the_ground", "The Marker and the Ground", QuestEventType.CARAVAN_WITNESSED, "*",
                    "A route marker has reached a bend that was not visible on the old map. The residents are relieved to see movement, but no one mistakes a marker for proof that every part of the road has been inspected.",
                    choice("inspect", "Check the next stretch before making a promise.", "knowledge", 6),
                    choice("wait", "Give the travellers time to choose a safer passage.", "care", 6),
                    choice("share", "Tell neighbouring households what is known and unknown.", "harmony", 6)),
            story("the_changed_stockpile", "The Changed Stockpile", QuestEventType.STOCKPILE_AUDITED, "changed",
                    "A physical inventory has changed since the last complete observation. The storekeeper does not assume theft or waste; several residents have been moving goods for work, repair and daily use.",
                    choice("trace", "Compare the recorded transfers before drawing conclusions.", "knowledge", 6),
                    choice("ask", "Speak to the people who used the stores.", "harmony", 6),
                    choice("reconcile", "Protect the remaining supplies while the record is checked.", "care", 6)),
            story("the_work_order_return", "The Work Order Return", QuestEventType.WORK_ORDER_COMPLETED, "*",
                    "A resident finishes a work order and leaves the station ready for the next person. The task is small, but its completion keeps a shared schedule from becoming a source of resentment.",
                    choice("maintain", "Make maintenance part of the work rather than an afterthought.", "care", 5),
                    choice("rotate", "Share the difficult shifts fairly.", "harmony", 5),
                    choice("record", "Keep a record of work that includes its limits.", "knowledge", 5)),
            story("the_shared_input", "The Shared Input", QuestEventType.ITEM_PRODUCED, "*",
                    "A finished item sits beside the ingredients that remain. A young craftworker asks whether the settlement values the output more than the careful decision not to waste what went into it.",
                    choice("account", "Record the ingredients and the finished item together.", "knowledge", 6),
                    choice("teach", "Show another resident how to use the recipe responsibly.", "care", 6),
                    choice("limit", "Set a production limit that respects the storehouse.", "harmony", 6)),
            story("the_council_minutes", "The Council Minutes", QuestEventType.MEETING_OBSERVED, "*",
                    "The minutes of a meeting are brief, but one resident remembers a concern that never reached the page. The council must decide whether to amend the record without making the quiet speaker feel exposed.",
                    choice("amend", "Add the concern with the speaker's permission.", "care", 6),
                    choice("context", "Record why the minutes were incomplete.", "knowledge", 6),
                    choice("revisit", "Return to the issue at a meeting with shared facilitation.", "harmony", 6)),
            story("the_boundary_repaired", "The Boundary Repaired", QuestEventType.PROPERTY_RESTORED, "*",
                    "A repaired boundary is stronger than before, but it no longer follows the line that one household remembers. The builders have to decide whether the repair should preserve the old mark or make the new agreement visible.",
                    choice("evidence", "Keep the old survey and the new agreement together.", "knowledge", 6),
                    choice("access", "Make sure the boundary does not block a needed path.", "care", 6),
                    choice("agreement", "Ask those affected to confirm the repaired line.", "harmony", 6)),
            story("the_careful_record", "The Careful Record", QuestEventType.CODED_NOTE, "*",
                    "A coded note can be read, but it contains a detail that belongs to a private conversation. The archivist asks whether understanding a message gives anyone the right to publish it.",
                    choice("consent", "Ask before sharing anything personal.", "care", 6),
                    choice("source", "Keep the decoded text with its source and limits.", "knowledge", 6),
                    choice("summary", "Preserve the lesson without repeating private details.", "reflection", 6)),
            story("the_trial_afterwards", "The Trial Afterwards", QuestEventType.BOSS_RESOLVED, "noncombat",
                    "The trial has ended peacefully, yet several residents remain unsettled. A non-hostile outcome does not erase fear or guarantee agreement about what happened next.",
                    choice("recover", "Give everyone time and practical help to recover.", "care", 6),
                    choice("explain", "Preserve the reasoning without turning it into a boast.", "knowledge", 6),
                    choice("listen", "Let witnesses describe their own experience.", "harmony", 6))    );

    private SideStoryService() {}

    public static void onEvent(ServerPlayer player, QuestEventType event, String rawTarget) {
        if (event == null) return;
        String target = rawTarget == null ? "*" : rawTarget.toLowerCase(Locale.ROOT);
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        for (SideStory story : STORIES) {
            if (story.event() != event || (!"*".equals(story.target()) && !story.target().equals(target))) continue;
            String key = player.getUUID() + "|" + story.id();
            if (data.get(RECORD, key).isPresent()) continue;
            CompoundTag record = new CompoundTag();
            record.putString("id", story.id());
            record.putString("title", story.title());
            record.putBoolean("unlocked", true);
            record.putBoolean("pending", true);
            record.putLong("unlockedTick", player.getServer().getTickCount());
            data.put(RECORD, key, record);
            player.sendSystemMessage(Component.literal("§6Side story discovered: " + story.title()));
            player.sendSystemMessage(Component.literal(story.prologue()));
            player.sendSystemMessage(Component.literal("Review options with /ancientbuilders sidequests."));
        }
    }

    /** Spoiler-safe data for the journal: locked stories and undiscovered titles are never exposed. */
    public static java.util.List<String> journalLines(ServerPlayer player) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        java.util.ArrayList<String> lines = new java.util.ArrayList<>();
        for (SideStory story : STORIES) {
            CompoundTag record = data.get(RECORD, player.getUUID() + "|" + story.id()).orElse(null);
            if (record == null || !record.getBoolean("unlocked")) continue;
            lines.add((record.getBoolean("pending") ? "[Decision pending] " : "[Recorded] ") + story.title());
            if (!record.getBoolean("pending")) {
                lines.add("  Decision: " + record.getString("choice"));
            } else {
                lines.add("  Available options: " + story.choices().stream().map(Choice::id)
                        .reduce((left, right) -> left + ", " + right).orElse("none"));
            }
        }
        if (lines.isEmpty()) lines.add("No optional story has been discovered yet. These records appear as you explore and interact with the world.");
        return java.util.List.copyOf(lines);
    }

    /** Button rows for the first pending, already-discovered optional story decision. */
    public static java.util.List<String> journalDecisionMarkers(ServerPlayer player) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        for (SideStory story : STORIES) {
            CompoundTag record = data.get(RECORD, player.getUUID() + "|" + story.id()).orElse(null);
            if (record == null || !record.getBoolean("unlocked") || !record.getBoolean("pending")) continue;
            return story.choices().stream()
                    .map(choice -> "@@DECISION|side_story|" + story.id() + "|" + choice.id() + "|" + choice.label() + "@@")
                    .toList();
        }
        return java.util.List.of();
    }

    public static int list(ServerPlayer player) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        player.sendSystemMessage(Component.literal("--- Side Stories ---"));
        int count = 0;
        for (SideStory story : STORIES) {
            CompoundTag record = data.get(RECORD, player.getUUID() + "|" + story.id()).orElse(null);
            if (record == null) continue;
            count++;
            player.sendSystemMessage(Component.literal((record.getBoolean("pending") ? "[Decision pending] " : "[Recorded] ")
                    + story.title() + " — " + story.id()));
            if (record.getBoolean("pending")) {
                for (Choice choice : story.choices()) {
                    player.sendSystemMessage(Component.literal("  " + choice.id() + ": " + choice.label()
                            + " — /ancientbuilders sidechoice " + story.id() + " " + choice.id()));
                }
            }
        }
        if (count == 0) player.sendSystemMessage(Component.literal("No side stories have been discovered yet. Explore, help residents and pay attention to unusual events."));
        return count;
    }

    public static int choose(ServerPlayer player, String storyId, String rawOption) {
        SideStory story = STORIES.stream().filter(candidate -> candidate.id().equals(storyId)).findFirst().orElse(null);
        if (story == null) {
            player.sendSystemMessage(Component.literal("Unknown side story. Use /ancientbuilders sidequests."));
            return 0;
        }
        String key = player.getUUID() + "|" + story.id();
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        CompoundTag record = data.get(RECORD, key).orElse(null);
        if (record == null || !record.getBoolean("pending")) {
            player.sendSystemMessage(Component.literal("That side-story decision is not pending."));
            return 0;
        }
        String option = rawOption == null ? "" : rawOption.toLowerCase(Locale.ROOT).strip();
        Choice selected = story.choices().stream().filter(candidate -> candidate.id().equals(option)).findFirst().orElse(null);
        if (selected == null) {
            player.sendSystemMessage(Component.literal("Unknown option. Use /ancientbuilders sidequests to review available choices."));
            return 0;
        }
        record.putString("choice", selected.id());
        record.putBoolean("pending", false);
        record.putLong("chosenTick", player.getServer().getTickCount());
        data.put(RECORD, key, record);

        CompoundTag campaign = data.get(CAMPAIGN, player.getUUID().toString()).orElseGet(CompoundTag::new);
        String scoreKey = "score_" + selected.score();
        campaign.putInt(scoreKey, Math.min(100_000, campaign.getInt(scoreKey) + selected.weight()));
        data.put(CAMPAIGN, player.getUUID().toString(), campaign);
        ChoiceConsequenceService.apply(player, "side_story_" + story.id(), selected.id(),
                selected.score(), selected.weight());
        BuilderWorldData.get(player.getServer()).appendJournalEntry(AdventureJournalEntry.create(
                "side_story_choice", story.id() + "_" + selected.id(),
                "I chose: " + selected.label(), player.serverLevel().dimension().location().toString(),
                player.getServer().getTickCount()));
        player.sendSystemMessage(Component.literal("Choice recorded: " + story.title() + "."));
        return 1;
    }

    private static SideStory story(String id, String title, QuestEventType event, String target,
                                   String prologue, Choice... choices) {
        return new SideStory(id, title, event, target, prologue, List.of(choices));
    }

    private static Choice choice(String id, String label, String score, int weight) {
        return new Choice(id, label, score, weight);
    }

    private record SideStory(String id, String title, QuestEventType event,
                             String target, String prologue, List<Choice> choices) {}
    private record Choice(String id, String label, String score, int weight) {}
}
