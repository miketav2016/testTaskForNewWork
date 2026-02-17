package taskBarBuilder

import akka.NotUsed
import akka.stream.Materializer
import akka.stream.scaladsl._

import java.time.{Duration, Instant}
import scala.concurrent.{ExecutionContext, Future}

object BarBuilderStream {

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

  /** Создает Flow для группировки сделок в бары с гарантированным порядком */
  def buildBarsFlow(interval: Duration): Flow[Trade, Bar, NotUsed] = {
    Flow[Trade]
      // Собираем все трейды и гарантируем порядок
      .fold(List.empty[Trade]) { (acc, trade) =>
        (acc :+ trade).sortBy(_.time)
      }
      // Создаем бары в правильном порядке
      .mapConcat { sortedTrades =>
        if (sortedTrades.isEmpty) {
          Nil
        } else {
          // Группируем по интервалам, сохраняя порядок
          val bars = scala.collection.mutable.ListBuffer[Bar]()
          var currentBarStart: Option[Instant] = None
          var currentBarTrades = List.empty[Trade]

          sortedTrades.foreach { trade =>
            val barStart = truncateToInterval(trade.time, interval)

            currentBarStart match {
              case Some(start) if start == barStart =>
                // Добавляем к текущему бару
                currentBarTrades = currentBarTrades :+ trade

              case Some(start) =>
                // Завершаем текущий бар
                bars += createBar(start, currentBarTrades, interval)
                // Начинаем новый бар
                currentBarStart = Some(barStart)
                currentBarTrades = List(trade)

              case None =>
                // Первый бар
                currentBarStart = Some(barStart)
                currentBarTrades = List(trade)
            }
          }

          // Добавляем последний бар
          currentBarStart.foreach { start =>
            bars += createBar(start, currentBarTrades, interval)
          }

          bars.toList
        }
      }
  }

  private def createBar(start: Instant, trades: List[Trade], interval: Duration): Bar = {
    val sorted = trades.sortBy(_.time)
    val open = sorted.head.price
    val close = sorted.last.price
    val high = sorted.map(_.price).max
    val low = sorted.map(_.price).min
    val end = start.plus(interval)

    Bar(start, end, open, close, high, low)
  }

  /** Асинхронная версия построения баров из последовательности */
  def buildBarsAsync(trades: Seq[Trade], interval: Duration)(
    implicit ec: ExecutionContext,
    materializer: Materializer
  ): Future[Seq[Bar]] = {
    Source(trades)
      .via(buildBarsFlow(interval))
      .runWith(Sink.seq)
  }
}