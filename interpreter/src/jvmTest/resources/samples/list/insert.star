lst = [1, 2, 3]
lst.insert(1, 99)
print(lst)
lst.insert(-1, 88)
print(lst)
lst.insert(100, 77)
print(lst)

# [1, 99, 2, 3]
# [1, 99, 2, 88, 3]
# [1, 99, 2, 88, 3, 77]
# 
