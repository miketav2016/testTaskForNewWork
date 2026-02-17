ThisBuild / version := "0.1.0-SNAPSHOT"

ThisBuild / scalaVersion := "2.13.17"

lazy val root = (project in file("."))
  .settings(
    name := "testTaskForNewWork"
  )
libraryDependencies += "com.typesafe.akka" %% "akka-stream" % "2.8.5"

libraryDependencies ++= Seq(
  "org.scalactic" %% "scalactic" % "3.2.7",
  "org.scalatest" %% "scalatest" % "3.2.18" % Test,
  "org.scala-lang.modules" %% "scala-parallel-collections" % "1.0.4"

)