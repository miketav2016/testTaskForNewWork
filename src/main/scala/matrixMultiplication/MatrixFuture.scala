import scala.concurrent.{Await, Future, ExecutionContext}
import scala.concurrent.duration._
import java.util.concurrent.Executors
import scala.util.Random
import scala.io.StdIn

object MatrixFuture {

  def main(args: Array[String]): Unit = {
    // 1. Информация о системе
    val availableCores = Runtime.getRuntime.availableProcessors()
    println(s"Доступно ядер: $availableCores")

    // 2. Ввод данных
    print("Размер матриц (N): ")
    val n = StdIn.readInt()
    print(s"Число потоков (1-$availableCores): ")
    val numThreads = StdIn.readInt()

    val matrixA = Array.fill(n, n)(Random.nextDouble())
    val matrixB = Array.fill(n, n)(Random.nextDouble())

    // 3. Создаем кастомный ExecutionContext для управления числом ядер
    val executor = Executors.newFixedThreadPool(numThreads)
    implicit val ec: ExecutionContext = ExecutionContext.fromExecutor(executor)

    try {
      println(s"\nВычисляю асинхронно через Future на $numThreads потоках...")
      val start = System.currentTimeMillis()

      // Разбиваем работу: каждая строка вычисляется в отдельной Future
      val futureRows: IndexedSeq[Future[(Int, Array[Double])]] = (0 until n).map { i =>
        Future {
          val rowRes = new Array[Double](n)
          for (j <- 0 until n) {
            var sum = 0.0
            for (k <- 0 until n) {
              sum += matrixA(i)(k) * matrixB(k)(j)
            }
            rowRes(j) = sum
          }
          (i, rowRes) // Возвращаем индекс строки и данные, чтобы сохранить порядок
        }
      }

      // Собираем все Future в одну
      val resultFuture = Future.sequence(futureRows)

      // Ожидаем завершения (в реальных приложениях так делать не стоит, но для консольного замера — ок)
      val finalMatrix = Await.result(resultFuture, 10.minutes)

      val end = System.currentTimeMillis()
      println(s"Завершено за: ${end - start} мс")

    } finally {
      // Обязательно закрываем пул, иначе программа не завершится
      executor.shutdown()
    }
  }
}
