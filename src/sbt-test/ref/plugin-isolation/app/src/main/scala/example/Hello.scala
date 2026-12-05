package example

@main def hello(args: String*): Unit =
  println(s"hi ${args.mkString(" ")}")
