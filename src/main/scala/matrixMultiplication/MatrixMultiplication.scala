package matrixMultiplication

import java.util.concurrent.ForkJoinPool
import scala.util.Random
import scala.collection.parallel.CollectionConverters._
import scala.collection.parallel.ForkJoinTaskSupport
import scala.io.StdIn // Для Scala 2.13+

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
    val resultPar = multiplyParallel(matrixA, matrixB,numCores)
    val endPar = System.currentTimeMillis()
    println(s"Параллельное выполнение: ${endPar - startPar} мс")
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
}
