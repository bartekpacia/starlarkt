load("hello") # will error: "load statement must import at least 1 symbol"
load("hello", "symbol")
load("module.star", "x", "y", "z")
load("module.star", "x", "y", "z")
#load("module.star", "x", y2="y", "z") # TODO: uncomment after kwargs are implemented
