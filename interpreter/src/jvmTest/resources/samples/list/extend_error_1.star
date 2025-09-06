lst = [1, 2]
print(lst)
lst.extend("ok")
print(lst)

# runtime-error: Runtime error: extend: got str, want iterable
# 
