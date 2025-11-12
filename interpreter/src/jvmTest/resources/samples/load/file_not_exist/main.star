print("starting main")
load("blah.star", "non_existent_member")

# runtime-error: Runtime error at line 2: Failed to load module 'blah.star': cannot load blah.star
# 
