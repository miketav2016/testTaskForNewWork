package Megaphon01

class Car(private var number: String,
          private var year: Int) {
  def getNumber: String = number

  def getYear: Int = year

  override def toString: String = "Car{" + "number='" + number + '\'' + ", year=" + year + '}'
}