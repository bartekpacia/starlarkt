## Taken from Starlark spec: https://github.com/google/starlark-go/blob/d457b4515e0ec7aa889d395a3d5b60732e814e73/doc/spec.md

def squarer():
    x = [0]
    def f():
      x[0] = x[0] + 1
      return x[0]*x[0]
    return f

sq = squarer()
print(sq(), sq(), sq(), sq())

# 1 4 9 16
# 
