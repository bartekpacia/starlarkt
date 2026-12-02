a = 10
def outer():
    def inner():
        print('value is ' + str(a))
    inner()
    a = 20
    inner()

outer()

# hello joe
# 
