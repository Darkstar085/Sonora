# Sonora-specific R8 rules.
# Add narrowly scoped rules here only when release shrinking identifies a required keep.

-keep class com.beatofthedrum.alacdecoder.** { *; }
-keep class org.jaudiotagger.** { *; }
-keep class io.github.itshedimisawi.vitro.** { *; }
-dontwarn io.github.itshedimisawi.vitro.**
