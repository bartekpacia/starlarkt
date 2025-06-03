def make_counter():
    i = 0
    def count():
        i = i + 1
        print(i)

    return count

counter = make_counter()
counter()
counter()

# runtime-error: Error: local variable i referenced before assignment
# 
# 
