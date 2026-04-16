import kotlin.test.*

// The task:
// 1. Read and understand the Hierarchy data structure described in this file.
// 2. Implement filter() function.
// 3. Implement more test cases.
//
// The task should take 30-90 minutes.
//
// When assessing the submission, we will pay attention to:
// - correctness, efficiency, and clarity of the code;
// - the test cases.

/**
 * A `Hierarchy` stores an arbitrary _forest_ (an ordered collection of ordered trees)
 * as an array of node IDs in the order of DFS traversal, combined with a parallel array of node depths.
 *
 * Parent-child relationships are identified by the position in the array and the associated depth.
 * Each tree root has depth 0, its children have depth 1 and follow it in the array, their children have depth 2 and follow them, etc.
 *
 * Example:
 * ```
 * nodeIds: 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11
 * depths:  0, 1, 2, 3, 1, 0, 1, 0, 1, 1, 2
 * ```
 , 
 * the forest can be visualized as follows:
 * ```
 * 1
 * - 2
 * - - 3
 * - - - 4
 * - 5
 * 6
 * - 7
 * 8
 * - 9
 * - 10
 * - - 11
 *```
 * 1 is a parent of 2 and 5, 2 is a parent of 3, etc. Note that depth is equal to the number of hyphens for each node.
 *
 * Invariants on the depths array:
 *  * Depth of the first element is 0.
 *  * If the depth of a node is `D`, the depth of the next node in the array can be:
 *      * `D + 1` if the next node is a child of this node;
 *      * `D` if the next node is a sibling of this node;
 *      * `d < D` - in this case the next node is not related to this node.
 */
interface Hierarchy {
    /** The number of nodes in the hierarchy. */
    val size: Int

    /**
     * Returns the unique ID of the node identified by the hierarchy index. The depth for this node will be `depth(index)`.
     * @param index must be non-negative and less than [size]
     * */
    fun nodeId(index: Int): Int

    /**
     * Returns the depth of the node identified by the hierarchy index. The unique ID for this node will be `nodeId(index)`.
     * @param index must be non-negative and less than [size]
     * */
    fun depth(index: Int): Int

    fun formatString(): String {
        return (0 until size).joinToString(
            separator = ", ",
            prefix = "[",
            postfix = "]"
        ) { i -> "${nodeId(i)}:${depth(i)}" }
    }
}

/**
 * A node is present in the filtered hierarchy iff its node ID passes the predicate and all of its ancestors pass it as well.
 */

fun Hierarchy.filter(nodeIdPredicate: (Int) -> Boolean): Hierarchy {
    val resultNodeIds = ArrayList<Int>(size)
    val resultDepths = ArrayList<Int>(size)
    var blockedDepth: Int? = null

    for (nodeIndex in 0..<size) {
        val depth = depth(nodeIndex)

        if (blockedDepth != null) {
            if (depth > blockedDepth) continue
            else blockedDepth = null
        }

        val nodeId = nodeId(nodeIndex)
        if (nodeIdPredicate(nodeId)) {
            resultNodeIds.add(nodeId)
            resultDepths.add(depth)
        } else {
            blockedDepth = depth
        }
    }

    return ArrayBasedHierarchy(
        resultNodeIds.toIntArray(),
        resultDepths.toIntArray(),
    )
}

class ArrayBasedHierarchy(
    private val myNodeIds: IntArray,
    private val myDepths: IntArray,
) : Hierarchy {
    override val size: Int = myDepths.size

    override fun nodeId(index: Int): Int = myNodeIds[index]

    override fun depth(index: Int): Int = myDepths[index]
}

class FilterTest {

    @Test
    fun testFilter() {
        val unfiltered: Hierarchy = ArrayBasedHierarchy(
            intArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11),
            intArrayOf(0, 1, 2, 3, 1, 0, 1, 0, 1, 1, 2)
        )
        val filteredActual: Hierarchy = unfiltered.filter { nodeId -> nodeId % 3 != 0 }
        val filteredExpected: Hierarchy = ArrayBasedHierarchy(
            intArrayOf(1, 2, 5, 8, 10, 11),
            intArrayOf(0, 1, 1, 0, 1, 2)
        )
        assertEquals(filteredExpected.formatString(), filteredActual.formatString())
    }

    @Test
    fun whenEmptyHierarchyThenReturnsEmpty() {
        val result = hierarchy().filter { true }
        assertHierarchyEquals(hierarchy(), result)
    }

    @Test
    fun whenPredicateAlwaysTrueThenKeepsEverything() {
        val testHierarchy = hierarchy(1 to 0, 2 to 1, 3 to 2, 4 to 1)
        assertHierarchyEquals(testHierarchy, testHierarchy.filter { true })
    }

    @Test
    fun whenPredicateAlwaysFalseThenReturnsEmpty() {
        val testHierarchy = hierarchy(1 to 0, 2 to 1, 3 to 1)
        assertHierarchyEquals(hierarchy(), testHierarchy.filter { false })
    }

    @Test
    fun singleRootPasses() {
        val testHierarchy = hierarchy(1 to 0)
        assertHierarchyEquals(testHierarchy, testHierarchy.filter { true })
    }

    @Test
    fun singleRootFails() {
        val testHierarchy = hierarchy(1 to 0)
        assertHierarchyEquals(hierarchy(), testHierarchy.filter { false })
    }

    @Test
    fun whenFilteredRootThenBlocksEntireSubtree() {
        val testHierarchy = hierarchy(1 to 0, 2 to 1, 3 to 1)
        assertHierarchyEquals(hierarchy(), testHierarchy.filter { it != 1 })
    }

    @Test
    fun whenFilteredInternalNodeThenBlocksItsDescendants() {
        val testHierarchy = hierarchy(1 to 0, 2 to 1, 3 to 2, 4 to 3, 5 to 1)
        val expected = hierarchy(1 to 0, 5 to 1)
        assertHierarchyEquals(expected, testHierarchy.filter { it != 2 })
    }

    @Test
    fun whenFilteredLeafThenRemovesOnlyThatLeaf() {
        val testHierarchy = hierarchy(1 to 0, 2 to 1, 3 to 1)
        val expected = hierarchy(1 to 0, 2 to 1)
        assertHierarchyEquals(expected, testHierarchy.filter { it != 3 })
    }

    @Test
    fun whenFilteredSiblingThenDoesNotAffectNextSibling() {
        val testHierarchy = hierarchy(1 to 0, 2 to 1, 3 to 1)
        val expected = hierarchy(1 to 0, 3 to 1)
        assertHierarchyEquals(expected, testHierarchy.filter { it != 2 })
    }

    @Test
    fun whenFilteredSiblingWithChildrenThenDoesNotAffectNextSibling() {
        val testHierarchy = hierarchy(1 to 0, 2 to 1, 3 to 2, 4 to 2, 5 to 1)
        val expected = hierarchy(1 to 0, 5 to 1)
        assertHierarchyEquals(expected, testHierarchy.filter { it != 2 })
    }

    @Test
    fun whenFilteredRootThenDoesNotAffectOtherRoots() {
        val testHierarchy = hierarchy(1 to 0, 2 to 1, 3 to 0, 4 to 1)
        val expected = hierarchy(3 to 0, 4 to 1)
        assertHierarchyEquals(expected, testHierarchy.filter { it != 1 })
    }

    @Test
    fun whenAllRootsFailThenReturnsEmpty() {
        val testHierarchy = hierarchy(1 to 0, 2 to 1, 3 to 0, 4 to 1)
        assertHierarchyEquals(hierarchy(), testHierarchy.filter { it > 10 })
    }

    private fun hierarchy(vararg pairs: Pair<Int, Int>): Hierarchy =
        ArrayBasedHierarchy(
            pairs.map { it.first }.toIntArray(),
            pairs.map { it.second }.toIntArray()
        )

    private fun assertHierarchyEquals(expected: Hierarchy, actual: Hierarchy) {
        val expectedIds    = (0..<expected.size).map { expected.nodeId(it) }
        val actualIds      = (0..<actual.size).map   { actual.nodeId(it)   }
        val expectedDepths = (0..<expected.size).map { expected.depth(it)  }
        val actualDepths   = (0..<actual.size).map   { actual.depth(it)    }
        assertEquals(expectedIds,    actualIds)
        assertEquals(expectedDepths, actualDepths)
    }
}
