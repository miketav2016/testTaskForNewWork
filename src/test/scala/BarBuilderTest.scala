import java.time.{Duration, Instant}
import org.scalatest.flatspec.AnyFlatSpec
import org.scalatest.matchers.should.Matchers
import taskBarBuilder.{BarBuilder, Trade}

class BarBuilderSpec extends AnyFlatSpec with Matchers {

  // Тестовые данные
  val testTrades: Seq[Trade] = Seq(
    Trade(Instant.parse("2024-10-09T10:01:03Z"), BigDecimal(100.0)),
    Trade(Instant.parse("2024-10-09T10:01:45Z"), BigDecimal(101.0)),
    Trade(Instant.parse("2024-10-09T10:02:12Z"), BigDecimal(99.0)),
    Trade(Instant.parse("2024-10-09T10:03:30Z"), BigDecimal(105.0)),
    Trade(Instant.parse("2024-10-09T10:03:50Z"), BigDecimal(102.0))
  )

  "BarBuilder.buildBars" should "return empty sequence for empty trades" in {
    val bars = BarBuilder.buildBars(Seq.empty, Duration.ofMinutes(1))
    bars shouldBe empty
  }

  it should "group trades into 1-minute bars correctly" in {
    val interval = Duration.ofMinutes(1)
    val bars = BarBuilder.buildBars(testTrades, interval)

    bars should have size 3

    // Первый бар: 10:01:00 - 10:02:00 (2 трейда)
    val bar1 = bars(0)
    bar1.startTime shouldBe Instant.parse("2024-10-09T10:01:00Z")
    bar1.endTime shouldBe Instant.parse("2024-10-09T10:02:00Z")
    bar1.openPrice shouldBe BigDecimal(100.0)
    bar1.highPrice shouldBe BigDecimal(101.0)
    bar1.lowPrice shouldBe BigDecimal(100.0)
    bar1.closePrice shouldBe BigDecimal(101.0)

    // Второй бар: 10:02:00 - 10:03:00 (1 трейд)
    val bar2 = bars(1)
    bar2.startTime shouldBe Instant.parse("2024-10-09T10:02:00Z")
    bar2.endTime shouldBe Instant.parse("2024-10-09T10:03:00Z")
    bar2.openPrice shouldBe BigDecimal(99.0)
    bar2.highPrice shouldBe BigDecimal(99.0)
    bar2.lowPrice shouldBe BigDecimal(99.0)
    bar2.closePrice shouldBe BigDecimal(99.0)

    // Третий бар: 10:03:00 - 10:04:00 (2 трейда)
    val bar3 = bars(2)
    bar3.startTime shouldBe Instant.parse("2024-10-09T10:03:00Z")
    bar3.endTime shouldBe Instant.parse("2024-10-09T10:04:00Z")
    bar3.openPrice shouldBe BigDecimal(105.0)
    bar3.highPrice shouldBe BigDecimal(105.0)
    bar3.lowPrice shouldBe BigDecimal(102.0)
    bar3.closePrice shouldBe BigDecimal(102.0)
  }

  it should "group trades into 2-minute bars correctly" in {
    val interval = Duration.ofMinutes(2)
    val bars = BarBuilder.buildBars(testTrades, interval)

    bars should have size 2

    // Первый бар: 10:01:00 - 10:03:00 (3 трейда)
    val bar1 = bars(0)
    bar1.startTime shouldBe Instant.parse("2024-10-09T10:01:00Z")
    bar1.endTime shouldBe Instant.parse("2024-10-09T10:03:00Z")


    bar1.openPrice shouldBe BigDecimal(100.0)
    bar1.highPrice shouldBe BigDecimal(101.0)
    bar1.lowPrice shouldBe BigDecimal(99.0)
    bar1.closePrice shouldBe BigDecimal(99.0)

    // Второй бар: 10:03:00 - 10:05:00 (2 трейда)
    val bar2 = bars(1)
    bar2.startTime shouldBe Instant.parse("2024-10-09T10:03:00Z")
    bar2.endTime shouldBe Instant.parse("2024-10-09T10:05:00Z")
    bar2.openPrice shouldBe BigDecimal(105.0)
    bar2.highPrice shouldBe BigDecimal(105.0)
    bar2.lowPrice shouldBe BigDecimal(102.0)
    bar2.closePrice shouldBe BigDecimal(102.0)
  }

  it should "handle single trade in interval" in {
    val singleTrade = Seq(Trade(Instant.parse("2024-10-09T10:01:30Z"), BigDecimal(100.0)))
    val bars = BarBuilder.buildBars(singleTrade, Duration.ofMinutes(1))

    bars should have size 1
    val bar = bars.head
    bar.startTime shouldBe Instant.parse("2024-10-09T10:01:00Z")
    bar.endTime shouldBe Instant.parse("2024-10-09T10:02:00Z")
    bar.openPrice shouldBe BigDecimal(100.0)
    bar.highPrice shouldBe BigDecimal(100.0)
    bar.lowPrice shouldBe BigDecimal(100.0)
    bar.closePrice shouldBe BigDecimal(100.0)
  }

  it should "work with 5-second intervals correctly" in {
    val trades5sec = Seq(
      Trade(Instant.parse("2024-10-09T10:01:03Z"), BigDecimal(100.0)), // попадает в 10:01:00-10:01:05
      Trade(Instant.parse("2024-10-09T10:01:07Z"), BigDecimal(101.0))  // попадает в 10:01:05-10:01:10
    )
    val interval = Duration.ofSeconds(5)
    val bars = BarBuilder.buildBars(trades5sec, interval)

    // Должно создать 2 разных бара
    bars should have size 2

    // Первый бар: 10:01:00 - 10:01:05
    val bar1 = bars(0)
    bar1.startTime shouldBe Instant.parse("2024-10-09T10:01:00Z")
    bar1.endTime shouldBe Instant.parse("2024-10-09T10:01:05Z")
    bar1.openPrice shouldBe BigDecimal(100.0)
    bar1.highPrice shouldBe BigDecimal(100.0)
    bar1.lowPrice shouldBe BigDecimal(100.0)
    bar1.closePrice shouldBe BigDecimal(100.0)

    // Второй бар: 10:01:05 - 10:01:10
    val bar2 = bars(1)
    bar2.startTime shouldBe Instant.parse("2024-10-09T10:01:05Z")
    bar2.endTime shouldBe Instant.parse("2024-10-09T10:01:10Z")
    bar2.openPrice shouldBe BigDecimal(101.0)
    bar2.highPrice shouldBe BigDecimal(101.0)
    bar2.lowPrice shouldBe BigDecimal(101.0)
    bar2.closePrice shouldBe BigDecimal(101.0)
  }

  it should "work with trades in same 5-second interval" in {
    val tradesSameInterval = Seq(
      Trade(Instant.parse("2024-10-09T10:01:01Z"), BigDecimal(100.0)), // оба в 10:01:00-10:01:05
      Trade(Instant.parse("2024-10-09T10:01:03Z"), BigDecimal(101.0))
    )
    val interval = Duration.ofSeconds(5)
    val bars = BarBuilder.buildBars(tradesSameInterval, interval)

    // Должен быть 1 бар
    bars should have size 1
    val bar = bars.head
    bar.startTime shouldBe Instant.parse("2024-10-09T10:01:00Z")
    bar.endTime shouldBe Instant.parse("2024-10-09T10:01:05Z")
    bar.openPrice shouldBe BigDecimal(100.0)
    bar.highPrice shouldBe BigDecimal(101.0)
    bar.lowPrice shouldBe BigDecimal(100.0)
    bar.closePrice shouldBe BigDecimal(101.0)
  }

  it should "maintain chronological order of bars" in {
    val interval = Duration.ofMinutes(1)
    val bars = BarBuilder.buildBars(testTrades, interval)

    // Проверяем что бары идут в хронологическом порядке
    bars.sliding(2).foreach {
      case Seq(bar1, bar2) =>
        bar1.startTime should be < bar2.startTime
        bar1.endTime should be < bar2.endTime
      case _ => // для последнего элемента
    }
  }

  it should "correctly calculate OHLC prices for complex scenario" in {
    val complexTrades = Seq(
      Trade(Instant.parse("2024-10-09T10:01:10Z"), BigDecimal(100.0)), // open
      Trade(Instant.parse("2024-10-09T10:01:20Z"), BigDecimal(105.0)), // high
      Trade(Instant.parse("2024-10-09T10:01:30Z"), BigDecimal(95.0)),  // low
      Trade(Instant.parse("2024-10-09T10:01:40Z"), BigDecimal(102.0))  // close
    )

    val bars = BarBuilder.buildBars(complexTrades, Duration.ofMinutes(1))

    bars should have size 1
    val bar = bars.head
    bar.startTime shouldBe Instant.parse("2024-10-09T10:01:00Z")
    bar.endTime shouldBe Instant.parse("2024-10-09T10:02:00Z")
    bar.openPrice shouldBe BigDecimal(100.0)
    bar.highPrice shouldBe BigDecimal(105.0)
    bar.lowPrice shouldBe BigDecimal(95.0)
    bar.closePrice shouldBe BigDecimal(102.0)
  }
}