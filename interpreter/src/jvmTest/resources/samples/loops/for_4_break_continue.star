def a():
    for i in range(10):
        if i == 8:
            print('break ' + str(i))
            break

        if i % 2 == 0:
            print('continue ' + str(i))
            continue

        print(i)

    return i 

print(a())

# continue 0
# 1
# continue 2
# 3
# continue 4
# 5
# continue 6
# 7
# break 8
# 8
# 
