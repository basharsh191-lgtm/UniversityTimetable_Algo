# UniversityTimetable

التشغيل من مجلد المشروع (JDK 21):

    javac -encoding UTF-8 -d out src/*.java
    java -cp out Main data/small.txt
    java -cp out Main data/full.txt
    java -cp out Main data/small.txt demo

لتشغيل اختبار الحالة (`State`):

    java -cp out StateTest