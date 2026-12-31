package com.ancientbuilders.story;

import com.ancientbuilders.data.BuilderWorldData;
import com.ancientbuilders.data.model.AdventureJournalEntry;
import com.ancientbuilders.society.LivingSocietyData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Locale;

/**
 * Authored, persistent campaign scenes and consequential player choices.
 * The content is intentionally delivered only in-game after its chapter unlocks.
 */
public final class CampaignNarrativeService {
    private static final String CAMPAIGN = "main_campaign";
    private static final List<ChapterScene> SCENES = List.of(
            new ChapterScene("A Mark That Was Not There",
                    "The first record is incomplete. Its surface carries a fresh mark, but the surrounding stone has weathered for ages. Someone has continued a conversation that should have ended long ago.",
                    "What should guide your first response?",
                    List.of(choice("study", "Study the mark before touching anything.", "knowledge", 2),
                            choice("preserve", "Protect the site and leave the record intact.", "care", 2),
                            choice("share", "Invite others to examine it with you.", "harmony", 2))),
            new ChapterScene("Three Skies, Three Accounts",
                    "The same old question appears in records separated by impossible distances. Their details disagree, yet each account preserves something the others have lost. A map alone cannot tell you which voice to trust.",
                    "How will you compare the accounts?",
                    List.of(choice("compare", "Compare evidence and keep uncertainty visible.", "reflection", 2),
                            choice("connect", "Bring the keepers of each account into conversation.", "harmony", 2),
                            choice("journey", "Travel onward and test the records yourself.", "exploration", 2))),
            new ChapterScene("A Place for Ordinary Days",
                    "A settlement is not defined only by its walls. Its routines, arguments, meals and quiet acts of care reveal more than a monument ever could. The people here have not agreed on what should happen next.",
                    "Where will you put your effort?",
                    List.of(choice("shelter", "Help make daily life safer and more stable.", "care", 3),
                            choice("listen", "Hear each side before proposing a solution.", "harmony", 3),
                            choice("record", "Preserve the accounts so no voice disappears.", "knowledge", 3))),
            new ChapterScene("What Memory Leaves Out",
                    "Several fragments fit together, but the completed pattern still leaves a space. The absence is deliberate—or it may be the limit of the person who made the record. The mechanism responds to the way you approach that uncertainty.",
                    "What matters most when a record is incomplete?",
                    List.of(choice("verify", "Seek another source before deciding.", "knowledge", 3),
                            choice("accept", "Accept that some uncertainty must remain.", "reflection", 3),
                            choice("restore", "Preserve the fragments for whoever comes later.", "care", 3))),
            new ChapterScene("The Cost of Stability",
                    "Two communities have reached a point where every available choice carries a cost. A quick victory could settle the dispute, but it would also make future cooperation harder. No one can make the decision without accepting responsibility for its effects.",
                    "What kind of outcome will you pursue?",
                    List.of(choice("mediate", "Seek an agreement both sides can live with.", "harmony", 4),
                            choice("protect", "Protect those most exposed to the consequences.", "care", 4),
                            choice("decide", "Make a difficult decision and accept its burden.", "resolve", 4))),
            new ChapterScene("The Measure of Strength",
                    "A guardian's challenge tests more than endurance. Its actions reflect a set of rules that can be read, answered or resisted. Strength may be necessary, but it is not the only measure of a capable traveller.",
                    "How will you approach the next trial?",
                    List.of(choice("understand", "Read the pattern and seek its purpose.", "knowledge", 4),
                            choice("endure", "Stand firm and protect those beside you.", "resolve", 4),
                            choice("negotiate", "Look for a peaceful way through the test.", "harmony", 4))),
            new ChapterScene("The Weight of Consequence",
                    "The later trials carry the memory of earlier decisions. Some doors open because you kept a promise; others remain closed because trust cannot be demanded. The world has become a witness to the person you chose to be.",
                    "What should your next act honour?",
                    List.of(choice("promise", "Keep faith with those who relied on you.", "care", 5),
                            choice("truth", "Put the clearest account ahead of comfort.", "knowledge", 5),
                            choice("repair", "Repair what can still be repaired.", "harmony", 5))),
            new ChapterScene("The Last Open Page",
                    "The journal has become larger than its first question. Every journey, friendship, disagreement and discovery has changed what the record means. The final page is not a command; it is an invitation to choose what should endure.",
                    "What legacy will you leave in the world?",
                    List.of(choice("discover", "Leave knowledge that others can build upon.", "knowledge", 6),
                            choice("reconcile", "Leave relationships stronger than you found them.", "harmony", 6),
                            choice("guard", "Leave a safer path for those who follow.", "care", 6)))
            ,new ChapterScene("The Paths Between",
                    "The roads between settlements are becoming as important as the places they connect. Travellers carry stories, supplies and old disagreements with them; every journey changes more than the traveller.",
                    "What should guide the next generation of travellers?",
                    List.of(choice("shelter", "Make the roads safer for those with little strength.", "care", 6),
                            choice("knowledge", "Mark reliable routes and preserve what is known.", "knowledge", 6),
                            choice("freedom", "Leave room for travellers to choose their own paths.", "exploration", 6))),
            new ChapterScene("The Price of Memory",
                    "A record can preserve a life, but it can also keep an old wound open. Some residents want every account protected; others believe that a memory should not decide the future forever.",
                    "How should difficult memories be kept?",
                    List.of(choice("protect", "Keep the record safe, even when it is painful.", "care", 7),
                            choice("context", "Preserve several accounts and their disagreements.", "knowledge", 7),
                            choice("release", "Allow those who remember to decide what they share.", "reflection", 7))),
            new ChapterScene("A World of Many Voices",
                    "The three realms do not speak with one voice. Even within a single settlement, people carry different histories, duties and hopes. A lasting peace cannot require every account to become identical.",
                    "What makes cooperation possible?",
                    List.of(choice("listen", "Make space for each community to speak.", "harmony", 8),
                            choice("evidence", "Build agreements on evidence that can be examined.", "knowledge", 8),
                            choice("care", "Protect those who bear the greatest risk.", "care", 8))),
            new ChapterScene("The Open Horizon",
                    "The first question has grown into a record of many lives. The world will continue after this page, and its next chapter will belong to people you may never meet. Your decision is not a command for them; it is the kind of inheritance you choose to leave.",
                    "What will you entrust to the future?",
                    List.of(choice("teach", "Leave knowledge that can be questioned and improved.", "knowledge", 9),
                            choice("connect", "Leave stronger bonds between different communities.", "harmony", 9),
                            choice("shelter", "Leave places where the vulnerable can begin again.", "care", 9))),
            new ChapterScene("The Shared Storehouse",
                    "A settlement's stores have become a meeting point for practical needs and difficult promises. A measured contribution may help today, but the way it is recorded will shape whether people trust the system tomorrow.",
                    "What should a shared storehouse protect first?",
                    List.of(choice("clarity", "Keep physical goods and reserve records distinct.", "knowledge", 10),
                            choice("need", "Prioritise households facing immediate shortages.", "care", 10),
                            choice("voice", "Let residents agree on the rules together.", "harmony", 10))),
            new ChapterScene("The Work Behind the Walls",
                    "The quiet work of a community is visible in its fields, tools and daily routines. The people who maintain them rarely appear in its grandest records, yet the settlement would change quickly without them.",
                    "How should their work be honoured?",
                    List.of(choice("teach", "Pass practical skills to the next generation.", "knowledge", 10),
                            choice("recognise", "Make room for every occupation to be valued.", "harmony", 10),
                            choice("rest", "Protect time for rest as carefully as time for work.", "care", 10))),
            new ChapterScene("A Promise Across Generations",
                    "A household has kept an old promise, but its younger members have inherited different hopes. They do not ask you to choose their future; they ask you to help them understand what they owe one another.",
                    "What makes a promise worth carrying forward?",
                    List.of(choice("listen", "Let each generation explain what the promise means.", "harmony", 10),
                            choice("remember", "Preserve the original account and its context.", "knowledge", 10),
                            choice("renew", "Allow the family to renew the promise in its own words.", "care", 10))),
            new ChapterScene("Watchfires at a Distance",
                    "Two communities have watched one another for so long that caution has become part of their identity. A recent exchange suggests that neither side knows how much the other has changed.",
                    "How will you approach the distance between them?",
                    List.of(choice("mediate", "Carry each account without altering its meaning.", "harmony", 11),
                            choice("verify", "Compare claims with independent records.", "knowledge", 11),
                            choice("protect", "Prevent the disagreement from endangering ordinary residents.", "care", 11))),
            new ChapterScene("A Map Made Together",
                    "The routes you have followed are only one version of the world. Local guides remember seasonal paths, safe resting places and warnings that no distant map can fully contain.",
                    "What belongs on a trustworthy map?",
                    List.of(choice("layers", "Preserve several accounts rather than one final version.", "knowledge", 11),
                            choice("access", "Mark safe passages for travellers with different needs.", "care", 11),
                            choice("share", "Invite every community to correct the record.", "harmony", 11))),
            new ChapterScene("The Measure of Mercy",
                    "A difficult trial has ended, but the people affected by it are still deciding what safety should mean. The outcome matters; so does what happens to those who must live beside one another afterwards.",
                    "What should follow a hard-won resolution?",
                    List.of(choice("repair", "Repair the harm that can still be repaired.", "care", 12),
                            choice("understand", "Preserve the causes and consequences for future learners.", "knowledge", 12),
                            choice("reconcile", "Give those affected a voice in the next agreement.", "harmony", 12))),
            new ChapterScene("When the Road Fails",
                    "A route that once seemed reliable has become uncertain. Supplies are delayed, travellers are changing their plans and no single settlement can solve the problem alone.",
                    "What should guide the response?",
                    List.of(choice("reserve", "Protect essential supplies before promising more.", "care", 12),
                            choice("adapt", "Record what failed and change the route plan.", "knowledge", 12),
                            choice("coordinate", "Ask neighbouring communities to share the burden.", "harmony", 12))),
            new ChapterScene("The Archive of Differences",
                    "Several accounts describe the same period in different ways. Their disagreements are not defects to erase; they reveal what each witness could see, what each chose to preserve and what remains beyond their knowledge.",
                    "How should the archive hold these accounts?",
                    List.of(choice("sources", "Keep every account with its source and limits.", "knowledge", 12),
                            choice("privacy", "Protect memories that were never offered for public use.", "care", 12),
                            choice("dialogue", "Invite witnesses to annotate where their memories differ.", "harmony", 12))),
            new ChapterScene("A Place for Return",
                    "A restored place has begun to feel familiar again. Some residents want it to become a shelter, others a workshop, and others a place where people can recover without being asked to explain themselves.",
                    "What should determine the place's future?",
                    List.of(choice("shelter", "Make safety its first purpose.", "care", 13),
                            choice("craft", "Give residents room to learn and build together.", "knowledge", 13),
                            choice("choice", "Let the people who use it shape its purpose.", "harmony", 13))),
            new ChapterScene("The Gathering of Neighbours",
                    "Residents from distant places have begun arriving with different customs and expectations. Their shared history is incomplete, but the gathering offers a chance to build trust through ordinary conversation rather than grand promises.",
                    "What should the gathering make possible?",
                    List.of(choice("welcome", "Make every visitor feel safe enough to speak.", "care", 13),
                            choice("exchange", "Create fair opportunities to share knowledge and goods.", "harmony", 13),
                            choice("record", "Preserve what each community hopes to carry home.", "knowledge", 13))),
            new ChapterScene("The Work That Remains",
                    "A public project has reached a point where no single person can finish it alone. Its unfinished parts are not failures; they are an invitation for others to decide what deserves their effort.",
                    "What should be left for those who follow?",
                    List.of(choice("tools", "Leave tools, instructions and room for improvement.", "knowledge", 14),
                            choice("people", "Leave strong relationships between those who will continue.", "harmony", 14),
                            choice("shelter", "Leave a useful place that can adapt to future needs.", "care", 14))),
            new ChapterScene("A Future Without Instructions",
                    "The record has grown beyond the people who first began it. There is no single instruction that can settle every future choice, and the world will continue to change after the gathering is over.",
                    "What is the most responsible inheritance?",
                    List.of(choice("question", "Leave knowledge that others are free to question.", "knowledge", 15),
                            choice("trust", "Leave communities able to disagree without breaking apart.", "harmony", 15),
                            choice("care", "Leave a world where those in need can still find help.", "care", 15))),
            new ChapterScene("A Garden That Returns",
                    "The fields now produce more than a settlement can use at once. A herbalist leaves the living plants to recover, while a grower argues that a harvest should be measured by what remains for tomorrow as much as by what is gathered today.",
                    "What should a good harvest leave behind?",
                    List.of(choice("regrow", "Protect the growing cycle even when stores are low.", "care", 16),
                            choice("share", "Distribute what is ready among households and visitors.", "harmony", 16),
                            choice("record", "Keep a record of the land's limits and seasons.", "knowledge", 16))),
            new ChapterScene("The Road Home",
                    "A route that once seemed dependable has become difficult. A delayed caravan has not been lost, but its arrival matters to people who planned around it. The residents must decide how much certainty they can promise one another.",
                    "How should a community respond to an uncertain journey?",
                    List.of(choice("prepare", "Keep an emergency reserve for delays.", "care", 16),
                            choice("inform", "Share honest route reports, even when they disappoint.", "knowledge", 16),
                            choice("adapt", "Change plans together rather than blame the traveller.", "harmony", 16))),
            new ChapterScene("The People Behind the Names",
                    "The grand record lists founders, guardians and famous decisions. A quieter archive records the people who repaired tools, tended gardens, welcomed newcomers and carried supplies without expecting a monument.",
                    "Whose work should the archive remember?",
                    List.of(choice("ordinary", "Give ordinary acts of care the same dignity as great deeds.", "care", 17),
                            choice("many", "Invite every household to preserve its own account.", "harmony", 17),
                            choice("evidence", "Keep the record precise and open to correction.", "knowledge", 17))),
            new ChapterScene("Promises Across Long Years",
                    "A younger generation has inherited promises made before its members were born. Some want to honour every promise unchanged; others ask whether responsibility sometimes means adapting an old agreement to a new world.",
                    "What makes an inherited promise worthy?",
                    List.of(choice("honour", "Keep faith unless those affected freely agree to change it.", "care", 17),
                            choice("review", "Revisit the promise with everyone who must live by it.", "harmony", 17),
                            choice("context", "Preserve the reasons behind it as well as its wording.", "knowledge", 17))),
            new ChapterScene("The Unmapped Passage",
                    "A route appears in records from more than one realm, but the accounts describe different approaches and different cautions. Nothing proves that the routes are identical. The safest map is the one that records what is known and leaves the rest open.",
                    "How should unexplored paths be approached?",
                    List.of(choice("cautious", "Mark only ground that has actually been observed.", "knowledge", 18),
                            choice("together", "Travel with companions who understand different dangers.", "harmony", 18),
                            choice("shelter", "Prepare places of refuge before travelling farther.", "care", 18))),
            new ChapterScene("An Invitation Without an Answer",
                    "The final pages are ready, but no one can promise that every invitation will be accepted or every question answered. The people you have met remain free to choose their own futures. Your record can offer a path, not command anyone to follow it.",
                    "What will your final invitation offer?",
                    List.of(choice("open", "Leave the door open for future travellers and new evidence.", "exploration", 19),
                            choice("together", "Offer a place where different communities can meet as equals.", "harmony", 19),
                            choice("quiet", "Leave a peaceful place where others may begin without pressure.", "reflection", 19))),
            new ChapterScene("The Barrel With a Name",
                    "A new store has been offered to the settlement, but the residents insist that the offer must remain specific. One barrel can become a shared resource without turning every nearby container into public property.",
                    "What should make a shared store trustworthy?",
                    List.of(choice("consent", "Register only what its owner deliberately offers.", "harmony", 20),
                            choice("record", "Keep its location and ownership easy to audit.", "knowledge", 20),
                            choice("steward", "Set aside the new space for households with urgent needs.", "care", 20))),
            new ChapterScene("The Work That Consumes",
                    "A workshop has begun producing useful goods, but each finished item has a cost in materials and time. The residents are learning that a production count means little unless the inputs are accounted for too.",
                    "What should a workshop measure first?",
                    List.of(choice("inputs", "Record every material consumed before counting the output.", "knowledge", 21),
                            choice("people", "Make sure the work supports the people who maintain it.", "care", 21),
                            choice("balance", "Let residents agree on fair priorities for shared materials.", "harmony", 21))),
            new ChapterScene("The Ground Beneath the Road",
                    "A visible route is only useful when it respects the ground beneath it. A safe path may bend around water, steep ground or a blocked passage, and the people who travel it need honest reports when no safe route is available.",
                    "What should a traveller trust most?",
                    List.of(choice("safety", "Prefer a safe detour to a dangerous shortcut.", "care", 22),
                            choice("evidence", "Mark only terrain that has actually been inspected.", "knowledge", 22),
                            choice("choice", "Keep route decisions visible to the communities they affect.", "harmony", 22))),
            new ChapterScene("A Place Made by Many Hands",
                    "The settlement now holds evidence of work by growers, craftworkers, archivists and travellers. No single occupation could keep it alive, and no one person's account can fully describe what the others contribute.",
                    "How should shared work be remembered?",
                    List.of(choice("many", "Give every occupation room to record its own work.", "harmony", 23),
                            choice("teach", "Pass practical knowledge to residents who want to learn.", "knowledge", 23),
                            choice("rest", "Protect time for recovery as well as productivity.", "care", 23))),
            new ChapterScene("An Archive of Living Questions",
                    "The archive contains more records than ever, yet the most careful researchers still mark some pages as provisional. A question can be preserved without being forced into an answer before the evidence is ready.",
                    "What should the archive do with uncertainty?",
                    List.of(choice("open", "Keep competing accounts together with their sources.", "knowledge", 24),
                            choice("private", "Protect personal memories that were never offered for public use.", "care", 24),
                            choice("dialogue", "Invite witnesses to discuss differences without demanding agreement.", "harmony", 24))),
            new ChapterScene("The Invitation That Remains",
                    "The record has reached another threshold, but the people in it are not pieces to be arranged. Each Builder, household and community remains free to accept, refuse or reshape an invitation. The meeting that matters must be one that people choose to attend.",
                    "What will you preserve as the final principle of this journey?",
                    List.of(choice("freedom", "Leave every person free to choose their own path.", "reflection", 25),
                            choice("welcome", "Keep a place ready for those who wish to meet.", "harmony", 25),
                            choice("continuity", "Leave knowledge and shelter for whoever comes next.", "care", 25))),
            new ChapterScene("The Store That Remembers Change",
                    "A settlement's stock has changed since the last record. Some goods arrived by trade, some were made in its workshops and some moved through ordinary hoppers. The new inventory is useful only if the record admits what it has actually observed.",
                    "What should a trustworthy store record preserve?",
                    List.of(choice("evidence", "Record only the contents of containers that are loaded and inspected.", "knowledge", 26),
                            choice("ownership", "Keep each shared barrel's designation explicit and revocable.", "harmony", 26),
                            choice("limits", "Mark incomplete observations as uncertain rather than guessing.", "reflection", 26))),
            new ChapterScene("The Road Is Not a Line",
                    "A route drawn between two settlements hides the ground between them. Water, steep slopes and blocked passages can make a direct line unsafe. The travellers ask for a path that can be explained, not merely a destination that can be named.",
                    "What should a route planner value first?",
                    List.of(choice("safe", "Prefer a safe known path, even when it is longer.", "care", 27),
                            choice("verify", "Record the ground that has actually been inspected.", "knowledge", 27),
                            choice("adapt", "Let travellers revise the route when conditions change.", "exploration", 27))),
            new ChapterScene("Tools Made for Travellers",
                    "The workshops now prepare maps, signals and practical supplies from materials that someone gathered. A tool is not free simply because it is useful; every finished item records the time and resources invested in it.",
                    "How should a community decide what to make?",
                    List.of(choice("need", "Prioritise tools that answer an immediate shared need.", "care", 28),
                            choice("measure", "Count both the materials consumed and the goods produced.", "knowledge", 28),
                            choice("share", "Let different occupations agree on a fair workshop schedule.", "harmony", 28))),
            new ChapterScene("A Household's Own Account",
                    "A household offers a record of its ordinary days, but not every member wants the same details preserved. Their memories belong first to the people who lived them, even when those memories might help the wider community.",
                    "How should the household's account be kept?",
                    List.of(choice("permission", "Ask each person what may be shared.", "care", 29),
                            choice("voices", "Keep separate accounts beside one another without forcing agreement.", "harmony", 29),
                            choice("context", "Record the circumstances that shaped each memory.", "knowledge", 29))),
            new ChapterScene("The Silence Between Records",
                    "Two inscriptions appear to describe the same passage, yet their wording and orientation differ. Neither should be discarded simply because it is inconvenient. The careful reader must distinguish what is observed from what is inferred.",
                    "What should happen when records disagree?",
                    List.of(choice("compare", "Keep both records and compare their physical context.", "knowledge", 30),
                            choice("wait", "Delay judgement until more evidence is found.", "reflection", 30),
                            choice("consult", "Ask people with different experiences to examine them together.", "harmony", 30))),
            new ChapterScene("The Council of Neighbours",
                    "Neighbouring communities have begun to meet more often. Their shared concerns do not erase their separate customs, and a council that speaks for everyone must not become a voice that silences anyone.",
                    "What should make a council legitimate?",
                    List.of(choice("consent", "Let each community decide what it is willing to share.", "harmony", 31),
                            choice("care", "Give the people facing the greatest risk a clear voice.", "care", 31),
                            choice("record", "Keep decisions, disagreements and reasons open to review.", "knowledge", 31))),
            new ChapterScene("The Last Trial of Measure",
                    "The latest challenge is not simply stronger than the earlier ones. It asks whether knowledge, patience and restraint remain available when the cost of failure becomes personal. The pattern can be studied, but the answer must still be chosen.",
                    "What will you carry into the final trial?",
                    List.of(choice("understand", "Study the pattern before acting.", "knowledge", 32),
                            choice("protect", "Keep companions safe before seeking a victory.", "care", 32),
                            choice("resolve", "Accept responsibility for the choice you make.", "resolve", 32))),
            new ChapterScene("A Place at the Table",
                    "The journey has gathered many accounts, but no record can decide on behalf of the people within it. A place has been prepared for those who choose to come. Nothing about the invitation removes their freedom to answer in their own way.",
                    "What should remain true when the gathering begins?",
                    List.of(choice("freedom", "Let every person arrive, speak or leave by their own choice.", "reflection", 33),
                            choice("welcome", "Make room for those whose paths rarely cross.", "harmony", 33),
                            choice("continuity", "Leave a record that future travellers can question and extend.", "knowledge", 33)))
,            new ChapterScene("The Span Between Settlements",
                    "Two settlements can now see one another's lights, but the route between them is not a promise of safety. A bridge project has drawn builders, growers and travellers into the same discussion, each measuring the work by a different risk.",
                    "What should the crossing protect first?",
                    List.of(choice("load", "Build for reliable supplies and ordinary daily use.", "care", 34),
                            choice("access", "Make room for travellers who cannot take the rough path.", "harmony", 34),
                            choice("record", "Document the terrain and repair conditions clearly.", "knowledge", 34))),
            new ChapterScene("The Weight of a Promise",
                    "A promise made in one season has become difficult to keep in another. The people who made it are still present, but the people who now bear its cost were not part of the original conversation.",
                    "How should an inherited promise be treated?",
                    List.of(choice("honour", "Keep it unless everyone affected freely agrees to revise it.", "care", 35),
                            choice("review", "Reopen the agreement with all those who live under it.", "harmony", 35),
                            choice("reasons", "Preserve its original purpose beside any new wording.", "knowledge", 35))),
            new ChapterScene("The Cartographer's Second Map",
                    "A new map does not replace the old one. It records a route that changed after a flood, a settlement that moved its entrance and a region that remains unknown because no traveller has safely crossed it.",
                    "What makes a map trustworthy?",
                    List.of(choice("observed", "Separate observed ground from estimates and rumours.", "knowledge", 35),
                            choice("voices", "Include the accounts of people who use each route.", "harmony", 35),
                            choice("shelter", "Mark safe places to rest before marking distant goals.", "care", 35))),
            new ChapterScene("A Harvest That Must Wait",
                    "The stores are low, but the field is not ready. A hurried harvest would provide a little food now and weaken the next season. The residents disagree about whether the present shortage changes that calculation.",
                    "What should guide the decision?",
                    List.of(choice("cycle", "Protect the growing cycle and seek another source.", "care", 36),
                            choice("share", "Ask every household to share the burden openly.", "harmony", 36),
                            choice("measure", "Record the likely costs before taking action.", "knowledge", 36))),
            new ChapterScene("When the Archive Disagrees",
                    "Two carefully kept records describe the same meeting differently. Their authors had different duties and saw different parts of the room. Neither account is complete, and forcing them into one version would destroy useful detail.",
                    "How should the archive preserve disagreement?",
                    List.of(choice("parallel", "Keep both accounts side by side with their sources.", "knowledge", 37),
                            choice("witnesses", "Invite the witnesses to explain what each could see.", "harmony", 37),
                            choice("privacy", "Protect details that were never offered for public use.", "care", 37))),
            new ChapterScene("The Council With No Chair",
                    "The council has no permanent chair. Its members rotate the work of listening, recording and checking whether decisions were carried out. The arrangement is slower than rule by one person, but it exposes problems that a single voice might miss.",
                    "What should give a council legitimacy?",
                    List.of(choice("rotation", "Share responsibility and rotate the difficult duties.", "harmony", 37),
                            choice("evidence", "Require a clear record for every consequential decision.", "knowledge", 37),
                            choice("care", "Judge the council by how it treats people with little power.", "care", 37))),
            new ChapterScene("A Trial of Restraint",
                    "A guardian's challenge can be ended by force, but its pattern also contains pauses and openings. The trial does not ask whether you can strike; it asks whether you can recognise the moment when striking would be unnecessary.",
                    "What does mastery require?",
                    List.of(choice("observe", "Learn the pattern before committing to an attack.", "knowledge", 38),
                            choice("spare", "Choose the non-hostile resolution when it is genuinely offered.", "care", 38),
                            choice("protect", "Defend companions without turning every danger into a feud.", "resolve", 38))),
            new ChapterScene("The Watch Without a Wall",
                    "A settlement has no high wall around it. Its residents rely on watch rotations, clear signals and neighbours who answer when someone calls for help. Some travellers consider the place undefended; those who live there describe a different kind of protection.",
                    "What should a watch preserve?",
                    List.of(choice("presence", "Make sure no household is left without support.", "care", 39),
                            choice("signals", "Keep warnings consistent and understandable to everyone.", "knowledge", 39),
                            choice("trust", "Build relationships so that warnings are believed and answered.", "harmony", 39))),
            new ChapterScene("The Names We Carry",
                    "A traveller remembers the name of a person who is absent from every official list. The name survives because someone used it in ordinary conversation and someone else took the time to write it down.",
                    "What gives a name a place in history?",
                    List.of(choice("record", "Preserve the name with the evidence that supports it.", "knowledge", 40),
                            choice("care", "Remember the person without demanding a public explanation.", "care", 40),
                            choice("share", "Invite others to add their own memories respectfully.", "harmony", 40))),
            new ChapterScene("The Price of a Shortcut",
                    "A shortcut would save time for the next caravan, but it crosses a fragile area and would leave little room for repair. The proposed longer route is less impressive and easier to maintain.",
                    "Which route deserves support?",
                    List.of(choice("repair", "Choose the route whose damage can be repaired locally.", "care", 41),
                            choice("inspect", "Survey both routes before committing shared resources.", "knowledge", 41),
                            choice("agree", "Let the communities who depend on it decide together.", "harmony", 41))),
            new ChapterScene("A Door Kept for Strangers",
                    "A household keeps a room ready for travellers, but the practice has become difficult to sustain. Some residents want to close the door; others suggest a rota so that welcome does not become an unspoken burden on one family.",
                    "How should hospitality be sustained?",
                    List.of(choice("rota", "Share the work and let each household choose its part.", "harmony", 42),
                            choice("limits", "Set honest limits so that help can continue without harm.", "care", 42),
                            choice("record", "Keep practical guidance for future hosts and guests.", "knowledge", 42))),
            new ChapterScene("The Meeting That Continues",
                    "The gathering has no final speaker and no single account that settles every question. People leave with different responsibilities, some agreements and several matters that will need another conversation. The record is complete enough to continue, not complete enough to close the world.",
                    "What should the next generation inherit?",
                    List.of(choice("questions", "Leave questions that can be examined without fear.", "knowledge", 43),
                            choice("care", "Leave relationships that make it possible to ask for help.", "care", 43),
                            choice("freedom", "Leave room for others to make choices you cannot foresee.", "reflection", 43))),
            new ChapterScene("The Measure of a Route",
                    "A route can be drawn as a straight line, but the ground has its own conditions. A safe passage bends around a flooded hollow, climbs where the stone allows it and pauses where the terrain has not yet been observed. The travellers ask whether a map should promise a destination or describe what is actually known.",
                    "What should a trustworthy route record?",
                    List.of(choice("ground", "Mark only terrain that has been safely observed.", "knowledge", 44),
                            choice("people", "Include the needs of those who must travel it.", "care", 44),
                            choice("change", "Keep the route open to revision when the world changes.", "reflection", 44))),
            new ChapterScene("Cargo Has a Cost",
                    "The storekeeper can account for every sack in the ledger, but the physical stores tell a more complicated story. Goods are moved, shared, borrowed and returned. The residents decide that an honest record must show both what is present and what is still promised.",
                    "How should shared resources be described?",
                    List.of(choice("separate", "Keep physical goods distinct from future promises.", "knowledge", 45),
                            choice("witness", "Make every transfer visible to the people affected.", "harmony", 45),
                            choice("reserve", "Protect a small reserve for unexpected need.", "care", 45))),
            new ChapterScene("A Worker's Mark",
                    "A workshop has produced useful goods for many seasons. Its ledger records outputs, but a resident points to the tools, repairs and careful pauses that made the work possible. The finished item is only one part of the story.",
                    "What deserves to be remembered about work?",
                    List.of(choice("inputs", "Record materials and limits as carefully as outputs.", "knowledge", 46),
                            choice("hands", "Remember the people who made the work possible.", "care", 46),
                            choice("rest", "Make rest and maintenance part of a fair schedule.", "harmony", 46))),
            new ChapterScene("A Council of Repairs",
                    "A damaged road, a worn roof and a broken water channel compete for the same limited help. Each repair matters, but the order changes who can travel, who can work and who must wait. The council asks for a decision that can be explained to those who bear its cost.",
                    "How should shared repairs be prioritised?",
                    List.of(choice("risk", "Address the danger that could harm people first.", "care", 47),
                            choice("access", "Restore routes that reconnect isolated households.", "harmony", 47),
                            choice("evidence", "Inspect each site and publish the reasons for the order.", "knowledge", 47))),
            new ChapterScene("The Quiet Witness",
                    "A witness remembers a meeting differently from the official record. They do not accuse anyone of lying; they simply stood where the room was quiet and heard a different part of the conversation. The archive has to decide how to preserve a perspective that cannot be independently confirmed.",
                    "What should the archive do with a single account?",
                    List.of(choice("label", "Keep it with a clear note about its source and limits.", "knowledge", 48),
                            choice("listen", "Invite other witnesses without pressuring them to agree.", "harmony", 48),
                            choice("privacy", "Protect the witness if public attention would cause harm.", "care", 48))),
            new ChapterScene("An Honest Archive",
                    "The archive now holds records from several generations. Some details have been corrected, some remain uncertain and some were never offered for public use. The archivists ask whether completeness is worth the loss of trust that can follow from recording everything.",
                    "What makes an archive worthy of trust?",
                    List.of(choice("provenance", "Preserve sources, corrections and uncertainty.", "knowledge", 49),
                            choice("consent", "Respect the boundaries set by the people remembered.", "care", 49),
                            choice("plural", "Keep disagreement visible instead of forcing one account.", "reflection", 49))),
            new ChapterScene("A Trial Beyond Victory",
                    "The final trial in this part of the journey is not measured by a trophy. Its challenge asks whether a traveller can protect others, recognise when force is unnecessary and accept that a peaceful resolution still requires courage. The witnesses wait for your account, not a boast.",
                    "What should remain after a difficult trial?",
                    List.of(choice("restraint", "Remember the moment when restraint mattered.", "reflection", 50),
                            choice("repair", "Help everyone affected recover and rebuild trust.", "care", 50),
                            choice("teach", "Share what was learned without turning it into a rule for every conflict.", "knowledge", 50))),
            new ChapterScene("The Gathering Still Has Room",
                    "The gathering has become larger than the first invitation. Some people have arrived, others have not, and no one is asked to surrender their own account to take part. The record closes this chapter by leaving space for those whose journeys are still unfolding.",
                    "What should the gathering promise to those who come later?",
                    List.of(choice("welcome", "Keep a place for every traveller who freely chooses to come.", "harmony", 51),
                            choice("truth", "Keep the record open to correction and new evidence.", "knowledge", 51),
                            choice("freedom", "Let every person decide what they will carry forward.", "reflection", 51))),
            new ChapterScene("A Cargo That Arrives",
                    "The first physical shipment has reached a settlement without being reduced to a line in an abstract ledger. The receiving storekeeper counts each item, checks the barrel and asks the travellers to witness the handoff. A delivery is complete only when the goods are truly there.",
                    "What should every delivery prove?",
                    List.of(choice("count", "Verify the goods against the journey record.", "knowledge", 52),
                            choice("witness", "Make the handoff visible to both communities.", "harmony", 52),
                            choice("need", "Prioritise the households that depend on the cargo.", "care", 52))),
            new ChapterScene("The People at the Receiving End",
                    "A shipment can solve one shortage while creating another. The receiving settlement has to decide how to distribute what arrived, and the people who carried it cannot make that decision for them.",
                    "Who should shape the distribution?",
                    List.of(choice("households", "Let the affected households describe their needs.", "care", 53),
                            choice("council", "Use an open council with a written account.", "harmony", 53),
                            choice("review", "Compare the request with the goods actually received.", "knowledge", 53))),
            new ChapterScene("What Cannot Be Carried",
                    "The road has carried tools, food and letters, but it cannot carry the reasons a promise was made. A traveller returns with a parcel and discovers that the most important part of the agreement was never written down.",
                    "How should an incomplete promise be repaired?",
                    List.of(choice("ask", "Ask those affected before changing its meaning.", "harmony", 54),
                            choice("record", "Preserve what is known and mark what remains uncertain.", "knowledge", 54),
                            choice("protect", "Avoid placing the burden on those with the least power.", "care", 54))),
            new ChapterScene("A Route Kept Open",
                    "A route is more than the shortest line between two places. It depends on the people who repair it, the travellers who report hazards and the settlements that agree to keep a safe passage available when conditions change.",
                    "What makes a road worth maintaining?",
                    List.of(choice("repair", "Maintain the parts that protect travellers first.", "care", 55),
                            choice("report", "Keep observations current and publicly understandable.", "knowledge", 55),
                            choice("share", "Distribute the work among every community that uses it.", "harmony", 55))),
            new ChapterScene("The Cost of Repair",
                    "A damaged crossing can be rebuilt quickly with scarce material, or slowly with local resources and a smaller burden on distant settlements. The council is asked to decide which cost should be made visible before work begins.",
                    "What should a repair plan disclose?",
                    List.of(choice("materials", "Show the full material cost and the source of each item.", "knowledge", 56),
                            choice("labour", "Count the time and risk carried by the workers.", "care", 56),
                            choice("agreement", "Seek consent from the settlements connected by the route.", "harmony", 56))),
            new ChapterScene("A Ledger Everyone Can Read",
                    "A new ledger uses plain names, clear quantities and a separate record for what is still in transit. People who once distrusted the storehouse can now ask what changed and receive an answer grounded in the physical stock.",
                    "What is the first duty of a shared record?",
                    List.of(choice("clarity", "Make every quantity understandable and traceable.", "knowledge", 57),
                            choice("privacy", "Protect personal details that do not belong in a public ledger.", "care", 57),
                            choice("correction", "Allow errors to be challenged and corrected openly.", "reflection", 57))),
            new ChapterScene("A Meeting Beyond the Storehouse",
                    "The settlements have learned how to exchange goods, but the next meeting concerns things no barrel can hold: old disagreements, family commitments and the freedom to refuse an agreement. No cargo ledger can decide these matters.",
                    "What should guide the next agreement?",
                    List.of(choice("listen", "Hear every affected voice before recording a decision.", "harmony", 58),
                            choice("boundaries", "Respect the right to decline without punishment.", "care", 58),
                            choice("evidence", "Keep the reasons and uncertainties beside the outcome.", "knowledge", 58))),
            new ChapterScene("The Roads We Leave Behind",
                    "The roads are used by people who never met the first builders of the route. Some passages have been repaired, others have been abandoned, and several remain unknown. The final record does not declare the world finished; it asks what kind of responsibility should outlast its authors.",
                    "What will you leave for travellers you may never meet?",
                    List.of(choice("open", "Leave safe routes and honest warnings, not promises of certainty.", "care", 59),
                            choice("teach", "Leave knowledge that others can test and improve.", "knowledge", 59),
                            choice("freedom", "Leave the next travellers free to choose a different road.", "reflection", 59)))    );

    private CampaignNarrativeService() {}

    public static void onChapterUnlocked(ServerPlayer player, int chapterIndex,
                                         LivingSocietyData data, CompoundTag record) {
        if (chapterIndex < 0 || chapterIndex >= SCENES.size()) return;
        String playerKey = player.getUUID().toString();
        String prefix = "story_" + chapterIndex + "_";
        if (record.getBoolean(prefix + "unlocked")) return;
        record.putBoolean(prefix + "unlocked", true);
        record.putBoolean(prefix + "choicePending", true);
        data.put(CAMPAIGN, playerKey, record);
        ChapterScene scene = SCENES.get(chapterIndex);
        player.sendSystemMessage(Component.literal("§6— " + scene.title() + " —"));
        player.sendSystemMessage(Component.literal(scene.prologue()));
        player.sendSystemMessage(Component.literal(scene.prompt()));
        for (Choice choice : scene.choices()) {
            player.sendSystemMessage(Component.literal("§e" + choice.id() + "§7: " + choice.label()));
        }
        player.sendSystemMessage(Component.literal("Choose with /ancientbuilders choice "
                + (chapterIndex + 1) + " <option>. You can make this decision later."));
    }

    public static boolean hasChoice(CompoundTag record, int chapterIndex) {
        return chapterIndex >= 0 && chapterIndex < SCENES.size()
                && record.contains("story_" + chapterIndex + "_choice");
    }

    /** Spoiler-safe campaign journal rows; only chapter titles already unlocked are returned. */
    public static void appendJournalStatus(ServerPlayer player, StringBuilder output) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        CompoundTag record = data.get(CAMPAIGN, player.getUUID().toString()).orElseGet(CompoundTag::new);
        int unlocked = Math.max(0, Math.min(SCENES.size(), record.getInt("chapter")));
        if (unlocked == 0) {
            output.append("No authored chapter scene has been unlocked yet.\n");
            return;
        }
        output.append("\nUnlocked chapter scenes:\n");
        for (int index = 0; index < unlocked; index++) {
            String prefix = "story_" + index + "_";
            String state = record.contains(prefix + "choice") ? "decision recorded" : "decision pending";
            output.append("  ").append(index + 1).append(". ").append(SCENES.get(index).title())
                    .append(" — ").append(state).append('\n');
        }
    }

    /** Marker rows are parsed into buttons by the client; only unlocked decisions are exposed. */
    public static List<String> journalDecisionMarkers(ServerPlayer player) {
        CompoundTag record = LivingSocietyData.get(player.getServer())
                .get(CAMPAIGN, player.getUUID().toString()).orElseGet(CompoundTag::new);
        int unlocked = Math.max(0, Math.min(SCENES.size(), record.getInt("chapter")));
        for (int index = 0; index < unlocked; index++) {
            String prefix = "story_" + index + "_";
            if (record.contains(prefix + "choice")) continue;
            final int chapterIndex = index;
            return SCENES.get(chapterIndex).choices().stream()
                    .map(choice -> "@@DECISION|campaign|" + chapterIndex + "|" + choice.id() + "|" + choice.label() + "@@")
                    .toList();
        }
        return List.of();
    }

    public static int show(ServerPlayer player) {
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        CompoundTag record = data.get(CAMPAIGN, player.getUUID().toString()).orElseGet(CompoundTag::new);
        int unlocked = Math.max(0, Math.min(SCENES.size(), record.getInt("chapter")));
        player.sendSystemMessage(Component.literal("--- Campaign Story Journal ---"));
        player.sendSystemMessage(Component.literal("Unlocked story chapters: " + unlocked + "/" + SCENES.size()));
        int pending = 0;
        for (int i = 0; i < unlocked; i++) {
            String prefix = "story_" + i + "_";
            ChapterScene scene = SCENES.get(i);
            boolean chosen = record.contains(prefix + "choice");
            player.sendSystemMessage(Component.literal((chosen ? "[Recorded] " : "[Decision pending] ")
                    + (i + 1) + ". " + scene.title()));
            if (!chosen) {
                pending++;
                player.sendSystemMessage(Component.literal("  Options: " + scene.choices().stream()
                        .map(Choice::id).reduce((a, b) -> a + ", " + b).orElse("none")
                        + " — /ancientbuilders choice " + (i + 1) + " <option>"));
            }
        }
        if (pending == 0) player.sendSystemMessage(Component.literal("All available chapter decisions are recorded."));
        return unlocked;
    }

    public static int choose(ServerPlayer player, int chapterIndex, String rawOption) {
        if (chapterIndex < 0 || chapterIndex >= SCENES.size()) {
            player.sendSystemMessage(Component.literal("That chapter number is not valid."));
            return 0;
        }
        LivingSocietyData data = LivingSocietyData.get(player.getServer());
        String playerKey = player.getUUID().toString();
        CompoundTag record = data.get(CAMPAIGN, playerKey).orElseGet(CompoundTag::new);
        String prefix = "story_" + chapterIndex + "_";
        if (chapterIndex >= record.getInt("chapter") || !record.getBoolean(prefix + "unlocked")) {
            player.sendSystemMessage(Component.literal("That story decision has not been unlocked."));
            return 0;
        }
        if (record.contains(prefix + "choice")) {
            player.sendSystemMessage(Component.literal("You have already recorded a decision for this chapter."));
            return 0;
        }
        String option = rawOption == null ? "" : rawOption.toLowerCase(Locale.ROOT).strip();
        Choice selected = SCENES.get(chapterIndex).choices().stream()
                .filter(choice -> choice.id().equals(option)).findFirst().orElse(null);
        if (selected == null) {
            player.sendSystemMessage(Component.literal("Unknown option. Available: " + SCENES.get(chapterIndex).choices()
                    .stream().map(Choice::id).reduce((a, b) -> a + ", " + b).orElse("none")));
            return 0;
        }
        record.putString(prefix + "choice", selected.id());
        record.putBoolean(prefix + "choicePending", false);
        String scoreKey = "score_" + selected.score();
        record.putInt(scoreKey, Math.min(100_000, record.getInt(scoreKey) + selected.weight()));
        data.put(CAMPAIGN, playerKey, record);
        ChoiceConsequenceService.apply(player, "chapter_" + chapterIndex, selected.id(),
                selected.score(), selected.weight());
        String summary = "I chose to " + selected.label().toLowerCase(Locale.ROOT);
        BuilderWorldData.get(player.getServer()).appendJournalEntry(AdventureJournalEntry.create(
                "campaign_choice", "chapter_" + chapterIndex + "_" + selected.id(), summary,
                player.serverLevel().dimension().location().toString(), player.getServer().getTickCount()));
        player.sendSystemMessage(Component.literal("Decision recorded. The choice will contribute to the legacy your actions create."));
        MainCampaignService.resumeAfterNarrativeChoice(player);
        return 1;
    }

    private static Choice choice(String id, String label, String score, int weight) {
        return new Choice(id, label, score, weight);
    }

    private record ChapterScene(String title, String prologue, String prompt, List<Choice> choices) {}
    private record Choice(String id, String label, String score, int weight) {}
}
