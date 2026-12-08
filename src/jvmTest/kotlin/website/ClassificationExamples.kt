package website

import com.pambrose.jev4k.JevApi
import com.pambrose.jev4k.MAX_CHOICE_OPTIONS
import com.pambrose.jev4k.jsonOf
import com.pambrose.jev4k.query

// --8<-- [start:taxonomy-walk]
// A tree of categories: each node maps child names to their own subtrees (empty for leaves).
data class Node(
    val children: Map<String, Node> = emptyMap(),
)

// Walk the taxonomy one level per request. Each option carries its subtree, so the model can see what
// lives under a branch before committing to it. Stop early when a level is too uncertain.
suspend fun classifyPath(
    jev: JevApi,
    item: String,
    root: Node,
    minProbability: Double = 0.6,
): List<String> {
    val path = mutableListOf<String>()
    var node = root
    while (node.children.isNotEmpty()) {
        val next = pickChild(jev, item, node, minProbability) ?: break // stop at the deepest ancestor it's sure of
        path += next
        node = node.children.getValue(next)
    }
    return path
}

private suspend fun pickChild(
    jev: JevApi,
    item: String,
    node: Node,
    minProbability: Double,
): String? {
    node.children.keys.singleOrNull()?.let { return it } // a single child needs no question
    // One option per child, and a Choice takes at most 255: split a wider level into groups in the taxonomy itself.
    require(node.children.size <= MAX_CHOICE_OPTIONS) { "A level has more than $MAX_CHOICE_OPTIONS children" }
    val level =
        jev
            .query(state = item) {
                choice("child", "Which direct child category best matches this item?") {
                    node.children.forEach { (name, child) -> name means jsonOf(child.children.keys.toList()) }
                }
            }.choice("child")
    // Gate on the pick's probability: the number of children changes from level to level, and with it what a
    // given confidence means.
    return level.choice.takeIf { level.topProbability >= minProbability }
}
// --8<-- [end:taxonomy-walk]

// --8<-- [start:shortlist-rerank]
data class Skill(
    val name: String,
    val summary: String,
    val details: String,
)

// For a large roster: rank everything cheaply, then judge the top few against their full details.
suspend fun suggestSkill(
    jev: JevApi,
    request: String,
    skills: List<Skill>,
): Skill? {
    if (skills.isEmpty()) return null
    // A Choice takes at most 255 options, so a larger roster is split into several Choices in the same request.
    val parts = skills.chunked(MAX_CHOICE_OPTIONS)
    val wide =
        jev.query(state = request) {
            parts.forEachIndexed { i, part ->
                choice("which_$i", "Which of these skills, if any, is the right one for the user's request?") {
                    part.forEach { it.name means it.summary }
                }
            }
            noul("needs_action", "Is the assistant being asked to act on the user's files, accounts, or services?")
        }
    if (!wide.noul("needs_action").isTrue(0.3)) return null

    // Each part's three likeliest skills go on to be judged against their full details.
    val shortlist =
        parts.indices
            .flatMap { i -> wide.choice("which_$i").ranked().take(3) }
            .map { (name, _) -> skills.first { it.name == name } }
    val detailed =
        jev.query(state = request) {
            choice("which", "Exactly one of these skills fits the request. Which one? Read what each actually does.") {
                shortlist.forEach { it.name means "${it.summary} — ${it.details}" }
            }
            shortlist.forEach { skill ->
                noul("fits_${skill.name}", "Does the skill '${skill.name}' do what the user asks? It: ${skill.summary}")
            }
        }
    // The Choice picks which skill; the independent Nouls decide whether to suggest one at all.
    return shortlist
        .first { it.name == detailed.choice("which").choice }
        .takeIf { detailed.nouls.values.any { it.isTrue(0.3) } }
}
// --8<-- [end:shortlist-rerank]
