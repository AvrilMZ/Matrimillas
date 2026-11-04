#### 1. Manejo de hijos de la clase BonusRule
Se maneja con la extensibilidad de BonusRule en los hijos para los eventos de bonificación tales y como: WeekendRule, ComboRule, DateRule, BirthdayRule, ComboRule ya había sido implementada, pero le hicieron modificación al método de llamada para la bonificación.

#### 2. Manejo de WeekendRule
La particularidad de weekend es que maneja sobre el fin de semana el cumplimiento de las submissions necesarias por el miembro del grupo, mientras dure este beneficio, de caso contrario no se tiene en cuenta si lo completa en una instancia posterior. Contempla que el día sea sábado o domingo.

#### 3. Manejo de DateRule
Esta regla maneja mediante el método isWithinRange el rango desde el momento del cumplimiento al que debería aplicar el bono y se evalúa el rango, en caso de no pertenecer a dicho rango, se descarta de forma directa el otorgamiento del bonus.

#### 4. Manejo de BirthdayRule
Pendiente de merge request...

| Ubicación          | Archivos             | Propósito                                                                                                               |
| ------------------ | -------------------- | ----------------------------------------------------------------------------------------------------------------------- |
| model/bonus/rules/ | BirthdayRule.java    | Maneja la regla de forma individual de cumpleaños.                                                                      |
| model/bonus/rules/ | BonusRule.java       | Maneja la regla con las características que pueden tener en común las reglas y de ellas se acreditan las necesarias.    |
| model/bonus/rules/ | ComboRule.java       | Maneja la regla de combos para cierta categoría en un grupo con determinadas características.                           |
| model/bonus/rules/ | DataRule.java        | Maneja un rango de fechas determinado para la regla de bonificación.                                                    |
| model/bonus/rules/ | WeekendRule.java     | Maneja la regla un fin de semana (sábado/domingo) una bonificación específica.                                          |
| src/tests          | TaskServiceTest.java | Filtra de  forma completa el uso de previews para los bonos y su manejo con la validaciones respectivas en los mockups. |

### Decisiones de diseño

##### 1. Manejo abstracto de clases hijas

* **Contexto:** en el flujo del patrón Visitor se construye una abstracción interna en la estructura para poder acceder de forma uniforme a las partes de la BonusRule de forma correcta con su validaciones de la parte lógica de forma correcta.
* **Decisión:** se usan 2 funcionalidades que se extraen por incumplir SRP appliesToTask y wouldApplyTo de meetsConditionForBonus, una para manejar validaciones para la Task de la submission y otra para validar condiciones del tipo de bonus que se está por acreditar en usuario, cuestiones reflejables del DTO de TaskBonusPreviewDTO en la UI.
* **Alternativas consideradas:** ninguna.
* **Motivo de la decisión:** respeta correctamente el código la convivencia con las responsabilidades que se debe adjudicar una función de forma correcta y no sobresaturarla porque complica el análisis del contenido de la misma y permite flexibilizar mucho más las conductas por tipo de bonus rule.