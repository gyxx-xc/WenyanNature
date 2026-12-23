# new symbol system

due to the feature of changing the tranditional and simplify chinese, some of 
the key var name need to be changed. However, currently many of imple of 
resolve var name is using switch, unable to change in runtime.

therefor, edit all switch to hashmap/array.

We probility need to union the package with current attr getter.

current we have 6 map impl in
WenyanBuiltinObjectType
WenyanBuiltinObject
CraftingAnswerChecker.CheckerWenyanObject

all are modifiedable in runtime