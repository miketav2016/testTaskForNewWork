import akka.actor.ActorSystem
import akka.stream.Materializer
import akka.stream.scaladsl.{Sink, Source}
import org.scalatest.BeforeAndAfterAll
import org.scalatest.flatspec.AnyFlatSpec
import org.scalatest.matchers.should.Matchers
import taskBarBuilder.{BarBuilderStream, Trade}

import java.time.{Duration, Instant}
import scala.concurrent.Await
import scala.concurrent.duration._

class BarBuilderStreamSpec extends AnyFlatSpec with Matchers with BeforeAndAfterAll {

  implicit val system: ActorSystem = ActorSystem("BarBuilderStreamSpec")
  implicit val materializer: Materializer = Materializer(system)
  implicit val ec: scala.concurrent.ExecutionContext = system.dispatcher

  // Тестовые данные
  val testTrades: Seq[Trade] = Seq(
    Trade(Instant.parse("2024-10-09T10:01:03Z"), BigDecimal(100.0)),
    Trade(Instant.parse("2024-10-09T10:01:45Z"), BigDecimal(101.0)),
    Trade(Instant.parse("2024-10-09T10:02:12Z"), BigDecimal(99.0)),
    Trade(Instant.parse("2024-10-09T10:03:30Z"), BigDecimal(105.0)),
    Trade(Instant.parse("2024-10-09T10:03:50Z"), BigDecimal(102.0))
  )

  "BarBuilderStream.buildBarsFlow" should "group trades into 1-minute bars in correct order" in {
    val future = Source(testTrades)
      .via(BarBuilderStream.buildBarsFlow(Duration.ofMinutes(1)))
      .runWith(Sink.seq)

    val bars = Await.result(future, 3.seconds)

    bars should have size 3

    // Проверяем порядок и временные метки
    bars(0).startTime shouldBe Instant.parse("2024-10-09T10:01:00Z")
    bars(0).endTime shouldBe Instant.parse("2024-10-09T10:02:00Z")
    bars(0).openPrice shouldBe BigDecimal(100.0)
    bars(0).highPrice shouldBe BigDecimal(101.0)
    bars(0).lowPrice shouldBe BigDecimal(100.0)
    bars(0).closePrice shouldBe BigDecimal(101.0)

    bars(1).startTime shouldBe Instant.parse("2024-10-09T10:02:00Z")
    bars(1).endTime shouldBe Instant.parse("2024-10-09T10:03:00Z")
    bars(1).openPrice shouldBe BigDecimal(99.0)
    bars(1).highPrice shouldBe BigDecimal(99.0)
    bars(1).lowPrice shouldBe BigDecimal(99.0)
    bars(1).closePrice shouldBe BigDecimal(99.0)

    bars(2).startTime shouldBe Instant.parse("2024-10-09T10:03:00Z")
    bars(2).endTime shouldBe Instant.parse("2024-10-09T10:04:00Z")
    bars(2).openPrice shouldBe BigDecimal(105.0)
    bars(2).highPrice shouldBe BigDecimal(105.0)
    bars(2).lowPrice shouldBe BigDecimal(102.0)
    bars(2).closePrice shouldBe BigDecimal(102.0)
  }

  it should "work with trades in same 5-second interval" in {
    val tradesSameInterval = Seq(
      Trade(Instant.parse("2024-10-09T10:01:01Z"), BigDecimal(100.0)),
      Trade(Instant.parse("2024-10-09T10:01:03Z"), BigDecimal(101.0))
    )

    val future = Source(tradesSameInterval)
      .via(BarBuilderStream.buildBarsFlow(Duration.ofSeconds(5)))
      .runWith(Sink.seq)

    val bars = Await.result(future, 3.seconds)

    // Оба трейда должны быть в одном баре
    bars should have size 1
    bars.head.startTime shouldBe Instant.parse("2024-10-09T10:01:00Z")
    bars.head.endTime shouldBe Instant.parse("2024-10-09T10:01:05Z")
    bars.head.openPrice shouldBe BigDecimal(100.0)
    bars.head.closePrice shouldBe BigDecimal(101.0)
    bars.head.highPrice shouldBe BigDecimal(101.0)
    bars.head.lowPrice shouldBe BigDecimal(100.0)
  }

  it should "work with trades in different 5-second intervals" in {
    val tradesDifferentIntervals = Seq(
      Trade(Instant.parse("2024-10-09T10:01:03Z"), BigDecimal(100.0)), // 10:01:00-10:01:05
      Trade(Instant.parse("2024-10-09T10:01:07Z"), BigDecimal(101.0))  // 10:01:05-10:01:10
    )

    val future = Source(tradesDifferentIntervals)
      .via(BarBuilderStream.buildBarsFlow(Duration.ofSeconds(5)))
      .runWith(Sink.seq)

    val bars = Await.result(future, 3.seconds)

    // Должно создать 2 разных бара
    bars should have size 2

    // Первый бар: 10:01:00 - 10:01:05
    bars(0).startTime shouldBe Instant.parse("2024-10-09T10:01:00Z")
    bars(0).endTime shouldBe Instant.parse("2024-10-09T10:01:05Z")
    bars(0).openPrice shouldBe BigDecimal(100.0)

    // Второй бар: 10:01:05 - 10:01:10
    bars(1).startTime shouldBe Instant.parse("2024-10-09T10:01:05Z")
    bars(1).endTime shouldBe Instant.parse("2024-10-09T10:01:10Z")
    bars(1).openPrice shouldBe BigDecimal(101.0)
  }

  "BarBuilderStream.buildBarsAsync" should "work asynchronously with correct order" in {
    val future = BarBuilderStream.buildBarsAsync(testTrades, Duration.ofMinutes(1))

    val bars = Await.result(future, 3.seconds)
    bars should have size 3

    // Проверяем что бары идут в правильном хронологическом порядке
    bars.map(_.startTime) should contain inOrder (
      Instant.parse("2024-10-09T10:01:00Z"),
      Instant.parse("2024-10-09T10:02:00Z"),
      Instant.parse("2024-10-09T10:03:00Z")
    )
  }

  override def afterAll(): Unit = {
    Await.result(system.terminate(), 5.seconds)
  }
}