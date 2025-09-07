print("hello".endswith("lo"))
print("hello".endswith("he"))
print("hello".endswith("he", 0, 2))
print("hello".endswith("lo", 0, 4))
print("hello".endswith("", 0, 0))
print("hello".endswith("", -1))

# True
# False
# True
# False
# True
# True
# 
