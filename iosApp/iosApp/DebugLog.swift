/// Prints in a debug build and does nothing in a release one, where the message is not even built.
/// Use it in place of `print`, and never for a key, a password or a token.
func debugLog(_ message: @autoclosure () -> String) {
    #if DEBUG
    print(message())
    #endif
}
