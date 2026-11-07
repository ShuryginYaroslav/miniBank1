package minibank;

import bank.domain.*;
import bank.application.*;
import bank.ports.*;
import bank.adapters.*;

public record Pair<K, V>(K key, V value) {
}
