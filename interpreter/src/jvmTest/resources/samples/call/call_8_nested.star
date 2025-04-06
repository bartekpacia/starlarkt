def outer(name):
    def inner():
        a = "joe"
        print('hello ' + a)
    inner()

outer("joe")

# hello joe
# 
