def mark(x):
    print(x)
    return x

#Expect left-to-right visitation under left fold
print("done 1: " + str(mark(False) or mark(False) or mark(True)))
print("done 2: " + str(mark(True) and mark(True) and mark(False)))

# False
# False
# True
# done 1: True
# True
# True
# False
# done 2: False
# 
