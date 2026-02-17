package taskBarBuilder

import java.time._


object BarBuilder {

  /** Находит начало интервала для данного времени */
  def truncateToInterval(time: Instant, interval: Duration): Instant = {
    val epochNanos = time.getEpochSecond * 1_000_000_000L + time.getNano
    val intervalNanos = interval.toNanos
    val truncatedNanos = (epochNanos / intervalNanos) * intervalNanos
    Instant.ofEpochSecond(
      truncatedNanos / 1_000_000_000L,
      truncatedNanos % 1_000_000_000L
    )
  }

  /** Группирует сделки в бары по заданному интервалу */
  def buildBars(trades: Seq[Trade], interval: Duration): Seq[Bar] = {
    trades
      .sortBy(_.time)
      .groupBy(t => truncateToInterval(t.time, interval))
      .toSeq
      .sortBy(_._1)
      .map { case (start, ts) =>
        val sorted = ts.sortBy(_.time)

        val open = sorted.head.price
        val close = sorted.last.price
        val high = sorted.map(_.price).max
        val low = sorted.map(_.price).min

        val end = start.plus(interval)
        Bar(start, end, open, close, high, low)
      }
  }
}