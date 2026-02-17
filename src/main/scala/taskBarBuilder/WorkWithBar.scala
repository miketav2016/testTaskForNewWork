package taskBarBuilder

import java.time.Instant

object WorkWithBar {
  //// сделка - цена время
  //// размер bar = time
  //// выход список  бар время начала  конца  цена начала конца  + min/max
  //val traitList = List((9, 300), (99, 3100),(994, 37100), (929, 13100))
  //val timeBarOneSection = 60
  //List.fill(timeBarOneSection)(60)
  //def dataSolver(traitList: List[(Int,Int)], timeBarOneSection: Int)= {}
  //    val priceMin = traitList.map{case (price,_)=> price}.min
  //    val priceMax = traitList.map{case (price,_)=> price}.max
  //
  //List.fill(timeBarOneSection)(60).foldLeft(List[].empty)

  val trades = Seq(
    Trade(Instant.parse("2025-10-09T10:01:03Z"), 100),
    Trade(Instant.parse("2025-10-09T10:01:45Z"), 101),
    Trade(Instant.parse("2025-10-09T10:02:12Z"), 99),
    Trade(Instant.parse("2025-10-09T10:03:30Z"), 105),
    Trade(Instant.parse("2025-10-09T10:03:50Z"), 102)
  )

  val bars = BarBuilder.buildBars(trades, java.time.Duration.ofSeconds(5))

  bars.foreach(println)

}
