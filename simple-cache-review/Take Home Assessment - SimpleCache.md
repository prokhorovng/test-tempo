## Code Review

You are reviewing the following code submitted as part of a task to implement an item cache in a highly concurrent application. The anticipated load includes: thousands of reads per second, hundreds of writes per second, tens of concurrent threads.
Your objective is to identify and explain the issues in the implementation that must be addressed before deploying the code to production. Please provide a clear explanation of each issue and its potential impact on production behaviour.

```kotlin
import java.util.concurrent.ConcurrentHashMap


class SimpleCache<K, V> {
    private val cache = ConcurrentHashMap<K, CacheEntry<V>>()
    private val ttlMs = 60000 // 1 minute

    data class CacheEntry<V>(val value: V, val timestamp: Long)

    /*
          Let’s discuss the key behavior. 
          Since this type is generic, we cannot infer anything about the equals() and hashCode() implementation from the method signature alone. 
          If the class is mutable, or implicitly mutable, modifying its state may also change its hash code.
   
          The logic around allowing existing values to be overwritten should also be discussed, along with the TTL behavior for those values.
        */
    fun put(key: K, value: V) {
        cache[key] = CacheEntry(value, System.currentTimeMillis())
    }

    /*
          At the moment, the method contains two operations, so it might not be atomic. 
          As a result, two or more threads could start handling the same cases.
   
          Another issue is cache memory. 
          The logic inside this method does not handle outdated entries, so the memory used by the cache keeps growing. 
          A discussion is needed on how outdated entries should be handled. The logic for handling timestamps of stored items should also be discussed, since they may either be updated or ignored. 
          If deletion is added inside the if() statement, the method will completely lose its atomic behavior.
        */
    fun get(key: K): V? {
        val entry = cache[key]
        if (entry != null) {
            if (System.currentTimeMillis() - entry.timestamp < ttlMs) {
                return entry.value
            }
        }
        return null
    }

    /*
          What could happen if thread A, or even several threads, calls put() while thread B calls size() concurrently? 
          In this case, it may be necessary to introduce a synchronization mechanism to ensure that get(), put(), and size() remain consistent. 
          Depending on the decision on sync. some lock from java.util.concurrent could be considered. 
          Otherwise, it should be clearly stated that size() may return only an approximate value rather than the exact current size.
        */
    fun size(): Int {
        return cache.size
    }
}
```
