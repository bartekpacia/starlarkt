1 - (2 * 3) < 4 == False

# TODO: This error should probably be (from starlark-go):
# "< does not associate with == (use parens)"

# runtime-error: Runtime error at line 1: operands 'int' and 'bool' aren't supported by operator ''<' (less)'
