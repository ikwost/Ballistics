"""Count independently reconciled checkout-evidence occurrences."""


def measure(occurrences):
    return {
        "numerator": sum(row["offline"] is True for row in occurrences),
        "denominator": len(occurrences),
    }
