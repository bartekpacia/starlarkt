def make_counter():
    lst = []
    def count():
        lst.append(1)
        print(lst)

    return count

counter = make_counter()
counter()
counter()

# [1]
# [1, 1]
# 
