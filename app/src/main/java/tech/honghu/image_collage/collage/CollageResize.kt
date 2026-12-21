package tech.honghu.image_collage.collage

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class ResizeAxis {
    Horizontal,
    Vertical,
}

data class ResizeHandle(
    val cellIndex: Int,
    val edgeIndex: Int,
    val axis: ResizeAxis,
    val x: Float,
    val y: Float,
)

private const val EDGE_EPSILON = 0.02f
private const val MIN_CELL_SPAN = 0.08f

fun resizeHandles(cells: List<NormCell>, cellIndex: Int): List<ResizeHandle> {
    val cell = cells.getOrNull(cellIndex) ?: return emptyList()
    if (cell.points.size < 3) return emptyList()
    return cell.points.indices.mapNotNull { edgeIndex ->
        val start = cell.points[edgeIndex]
        val end = cell.points[(edgeIndex + 1) % cell.points.size]
        if (liesOnCanvasBoundary(start, end)) return@mapNotNull null
        val axis = resizeAxis(start, end)
        val connected = connectedDivider(cells, cellIndex, edgeIndex, axis)
        if (connected.none { it.cellIndex != cellIndex }) return@mapNotNull null
        ResizeHandle(
            cellIndex = cellIndex,
            edgeIndex = edgeIndex,
            axis = axis,
            x = (start.x + end.x) / 2f,
            y = (start.y + end.y) / 2f,
        )
    }
}

fun moveResizeHandle(
    cells: List<NormCell>,
    cellIndex: Int,
    edgeIndex: Int,
    deltaX: Float,
    deltaY: Float,
): List<NormCell> {
    val cell = cells.getOrNull(cellIndex) ?: return cells
    if (edgeIndex !in cell.points.indices) return cells
    val start = cell.points[edgeIndex]
    val end = cell.points[(edgeIndex + 1) % cell.points.size]
    if (liesOnCanvasBoundary(start, end)) return cells
    val axis = resizeAxis(start, end)
    val moving = dividerVertices(cells, cellIndex, edgeIndex, axis)
    if (moving.isEmpty()) return cells
    val requested = if (axis == ResizeAxis.Horizontal) deltaX else deltaY
    val delta = requested.coerceIn(minDelta(cells, moving, axis), maxDelta(cells, moving, axis))
    if (abs(delta) < 0.0001f) return cells
    return cells.mapIndexed { index, normCell ->
        normCell.copy(
            points = normCell.points.mapIndexed { pointIndex, point ->
                if (index to pointIndex !in moving) {
                    point
                } else if (axis == ResizeAxis.Horizontal) {
                    point.copy(x = (point.x + delta).coerceIn(0f, 1f))
                } else {
                    point.copy(y = (point.y + delta).coerceIn(0f, 1f))
                }
            },
        )
    }
}

private data class EdgeRef(
    val cellIndex: Int,
    val edgeIndex: Int,
)

private fun resizeAxis(start: NormPoint, end: NormPoint): ResizeAxis =
    if (abs(end.x - start.x) >= abs(end.y - start.y)) ResizeAxis.Vertical else ResizeAxis.Horizontal

private fun liesOnCanvasBoundary(start: NormPoint, end: NormPoint): Boolean {
    val epsilon = 0.01f
    val onLeft = start.x <= epsilon && end.x <= epsilon
    val onRight = start.x >= 1f - epsilon && end.x >= 1f - epsilon
    val onTop = start.y <= epsilon && end.y <= epsilon
    val onBottom = start.y >= 1f - epsilon && end.y >= 1f - epsilon
    return onLeft || onRight || onTop || onBottom
}

private fun dividerVertices(
    cells: List<NormCell>,
    cellIndex: Int,
    edgeIndex: Int,
    axis: ResizeAxis,
): Set<Pair<Int, Int>> {
    return connectedDivider(cells, cellIndex, edgeIndex, axis).flatMap { edge ->
        val count = cells[edge.cellIndex].points.size
        listOf(
            edge.cellIndex to edge.edgeIndex,
            edge.cellIndex to ((edge.edgeIndex + 1) % count),
        )
    }.toSet()
}

private fun connectedDivider(
    cells: List<NormCell>,
    cellIndex: Int,
    edgeIndex: Int,
    axis: ResizeAxis,
): List<EdgeRef> {
    val start = EdgeRef(cellIndex, edgeIndex)
    val line = dividerCoordinate(cells, start, axis) ?: return emptyList()
    val candidates = cells.flatMapIndexed { index, cell ->
        cell.points.indices.map { EdgeRef(index, it) }
    }.filter { edge ->
        val coordinate = dividerCoordinate(cells, edge, axis) ?: return@filter false
        abs(coordinate - line) <= EDGE_EPSILON
    }
    val visited = linkedSetOf(start)
    val pending = ArrayDeque<EdgeRef>()
    pending.add(start)
    while (pending.isNotEmpty()) {
        val current = pending.removeFirst()
        val currentSpan = edgeSpan(cells, current, axis)
        candidates.forEach { candidate ->
            if (candidate in visited) return@forEach
            val span = edgeSpan(cells, candidate, axis)
            val touches = span.second >= currentSpan.first - EDGE_EPSILON &&
                span.first <= currentSpan.second + EDGE_EPSILON
            if (touches) {
                visited.add(candidate)
                pending.add(candidate)
            }
        }
    }
    return visited.toList()
}

private fun dividerCoordinate(cells: List<NormCell>, edge: EdgeRef, axis: ResizeAxis): Float? {
    val (start, end) = edgePoints(cells, edge)
    val edgeAxis = resizeAxis(start, end)
    if (edgeAxis != axis) return null
    return if (axis == ResizeAxis.Horizontal) (start.x + end.x) / 2f else (start.y + end.y) / 2f
}

private fun edgeSpan(cells: List<NormCell>, edge: EdgeRef, axis: ResizeAxis): Pair<Float, Float> {
    val (start, end) = edgePoints(cells, edge)
    return if (axis == ResizeAxis.Horizontal) {
        min(start.y, end.y) to max(start.y, end.y)
    } else {
        min(start.x, end.x) to max(start.x, end.x)
    }
}

private fun edgePoints(cells: List<NormCell>, edge: EdgeRef): Pair<NormPoint, NormPoint> {
    val points = cells[edge.cellIndex].points
    return points[edge.edgeIndex] to points[(edge.edgeIndex + 1) % points.size]
}

private fun minDelta(
    cells: List<NormCell>,
    moving: Set<Pair<Int, Int>>,
    axis: ResizeAxis,
): Float {
    var limit = -1f
    moving.forEach { (cellIndex, pointIndex) ->
        val point = cells[cellIndex].points[pointIndex]
        limit = max(limit, if (axis == ResizeAxis.Horizontal) -point.x else -point.y)
    }
    affectedCells(moving).forEach { cellIndex ->
        val points = cells[cellIndex].points
        val movingPoints = points.filterIndexed { index, _ -> cellIndex to index in moving }
        val fixedPoints = points.filterIndexed { index, _ -> cellIndex to index !in moving }
        if (movingPoints.isEmpty() || fixedPoints.isEmpty()) return@forEach
        val movingCoord = movingPoints.map { if (axis == ResizeAxis.Horizontal) it.x else it.y }.average().toFloat()
        val before = fixedPoints
            .map { if (axis == ResizeAxis.Horizontal) it.x else it.y }
            .filter { it < movingCoord - 0.001f }
            .maxOrNull()
        if (before != null) {
            limit = max(limit, before + MIN_CELL_SPAN - movingCoord)
        }
    }
    return limit
}

private fun maxDelta(
    cells: List<NormCell>,
    moving: Set<Pair<Int, Int>>,
    axis: ResizeAxis,
): Float {
    var limit = 1f
    moving.forEach { (cellIndex, pointIndex) ->
        val point = cells[cellIndex].points[pointIndex]
        limit = min(limit, if (axis == ResizeAxis.Horizontal) 1f - point.x else 1f - point.y)
    }
    affectedCells(moving).forEach { cellIndex ->
        val points = cells[cellIndex].points
        val movingPoints = points.filterIndexed { index, _ -> cellIndex to index in moving }
        val fixedPoints = points.filterIndexed { index, _ -> cellIndex to index !in moving }
        if (movingPoints.isEmpty() || fixedPoints.isEmpty()) return@forEach
        val movingCoord = movingPoints.map { if (axis == ResizeAxis.Horizontal) it.x else it.y }.average().toFloat()
        val after = fixedPoints
            .map { if (axis == ResizeAxis.Horizontal) it.x else it.y }
            .filter { it > movingCoord + 0.001f }
            .minOrNull()
        if (after != null) {
            limit = min(limit, after - MIN_CELL_SPAN - movingCoord)
        }
    }
    return limit
}

private fun affectedCells(moving: Set<Pair<Int, Int>>): Set<Int> = moving.map { it.first }.toSet()
