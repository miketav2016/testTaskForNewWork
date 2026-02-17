package matrixMultiplication

import java.util.concurrent.{Executors, ForkJoinPool}
import scala.util.Random
import scala.collection.parallel.CollectionConverters._
import scala.collection.parallel.ForkJoinTaskSupport
import scala.concurrent.duration.DurationInt
import scala.concurrent.{Await, ExecutionContext, Future}
import scala.io.StdIn

object MatrixMultiplication {

  def main(args: Array[String]): Unit = {
    val availableCores = Runtime.getRuntime.availableProcessors()
    println(s"Доступно логических процессоров: $availableCores")
    print(s"На скольких процессорах выполнять (1-$availableCores)? ")
    val numCores = StdIn.readInt()

    // 2. Ввод данных пользователем
    // Задаем размерность (N x N)
    print("Введите размерность матриц (N): ")
    //val n = 500
    val n = StdIn.readInt()


    println(s"Генерация матриц размером $n x $n...")

    val matrixA = Array.fill(n, n)(Random.nextDouble())
    val matrixB = Array.fill(n, n)(Random.nextDouble())

    // 1. Последовательное умножение
    val startSeq = System.currentTimeMillis()
    val resultSeq = multiplySequential(matrixA, matrixB)
    val endSeq = System.currentTimeMillis()
    println(s"Последовательное выполнение: ${endSeq - startSeq} мс")

    // 2. Параллельное умножение
    val startPar = System.currentTimeMillis()
    val resultPar = multiplyParallel(matrixA, matrixB, numCores)
    val endPar = System.currentTimeMillis()
    println(s"Параллельное выполнение: ${endPar - startPar} мс")
    // 3. Параллельное умножение
    val startF = System.currentTimeMillis()
    val resultF = multiplyF(matrixA, matrixB, numCores)
    val endF = System.currentTimeMillis()
    println(s"Future выполнение: ${endF - startF} мс")
  }

  // Последовательный алгоритм
  def multiplySequential(a: Array[Array[Double]], b: Array[Array[Double]]): Array[Array[Double]] = {
    val n = a.length
    val res = Array.ofDim[Double](n, n)
    for (i <- 0 until n) {
      for (j <- 0 until n) {
        var sum = 0.0
        for (k <- 0 until n) {
          sum += a(i)(k) * b(k)(j)
        }
        res(i)(j) = sum
      }
    }
    res
  }

  // Параллельный алгоритм (распараллеливание внешнего цикла по строкам)

  def multiplyParallel(a: Array[Array[Double]], b: Array[Array[Double]], cores: Int): Array[Array[Double]] = {
    val n = a.length
    val rows = (0 until n).toArray.par // Создаем параллельную коллекцию

    // Настраиваем пул потоков под выбранное количество ядер
    rows.tasksupport = new ForkJoinTaskSupport(new ForkJoinPool(cores))

    rows.map { i =>
      val rowRes = new Array[Double](n)
      for (j <- 0 until n) {
        var sum = 0.0
        for (k <- 0 until n) {
          sum += a(i)(k) * b(k)(j)
        }
        rowRes(j) = sum
      }
      rowRes
    }.toArray
  }

  def multiplyF(matrixA: Array[Array[Double]], matrixB: Array[Array[Double]], cores: Int) = {
    // Создаем кастомный ExecutionContext для управления числом ядер
    val executor = Executors.newFixedThreadPool(cores)
    implicit val ec: ExecutionContext = ExecutionContext.fromExecutor(executor)
    try {
      val n = matrixA.length
      println(s"\nВычисляю асинхронно через Future на $cores потоках...")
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
