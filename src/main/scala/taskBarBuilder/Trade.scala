package taskBarBuilder

import java.time.Instant


case class Trade(time: Instant,
                 price: BigDecimal)
case class Bar(
                startTime: Instant,
                endTime: Instant,
                openPrice: BigDecimal,
                closePrice: BigDecimal,
                highPrice: BigDecimal,
                lowPrice: BigDecimal
              )