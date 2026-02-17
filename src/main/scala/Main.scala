import java.util
import scala.collection.convert.ImplicitConversions.`collection AsScalaIterable`


object Main {
  def main(args: Array[String]) {


    println("res.mkString")
    /*
    Условие: Дан список авто, необходимо вывести на экран среднее значение года выпуска по региону.
    Регионы 77, 177, 777 для простоты считаются разными. Необходимо дать сложностные оценки по количеству операций и памяти.
    77=177
     */
      val cars = util.Arrays.asList(
        new Car("а121мм16", 2016),
        new Car("а133мм16", 2011),
        new Car("а123ох16", 2012),
        new Car("в888хо178", 2022),
        new Car("в777хх178", 2007),
        new Car("в123хх77", 2002)
      ).toList

      val map: Map[Int, List[Int]] = Map()
      val carMaps = cars.foldLeft(map) { case (acc, carrentCar) =>
        val region = carrentCar.getNumber.substring(6).toInt
        acc + (
          region -> (List(carrentCar.getYear) ++ acc.getOrElse(region, List.empty))
          )
      }
      val res = carMaps.map(data => ( data._1 -> (data._2.sum).toDouble / data._2.size))
      println(res.mkString(""," \n", ""))
      //System.out.println(cars)
    }
}


