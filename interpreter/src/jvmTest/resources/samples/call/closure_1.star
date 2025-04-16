a = 5
def outer():
    b = 10
    def inner():
        print('a is ' + str(a) + ', b is ' + str(b))
    return inner

outer()() # call the function that is returned from calling function 'outer'

# a is 5, b is 10
# 
