package interpreter

enum Token {
  case IDENT(name: String)
  case LET
  case IF
  case THEN
  case ELSE
  case ARROW
  case REC
  case IN
  case FUN
  case TRUE
  case FALSE
  case EQ
  case EQEQ
  case NEQ
  case LT
  case GT
  case NUM(value: Int)
  case MINUS
  case PLUS
  case MULTIPLIER
  case DIVISOR
  case LPAREN
  case RPAREN
  case EOF
}