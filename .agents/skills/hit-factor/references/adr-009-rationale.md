Practical shooting disciplines—most notably IPSC (International Practical Shooting Confederation) and USPSA (United States Practical Shooting Association)—evaluate shooter performance through **Hit Factor (HF)**, defined mathematically as:
$$\text{Hit Factor} = \frac{\text{Points Earned}}{\text{Time Elapsed (seconds)}} = \frac{\text{Gross Points} - \text{Penalties}}{\text{Stage Time}}$$

In competitive shooting, Hit Factor is the ultimate metric of shooting efficiency. A competitor who shoots all Alpha hits very slowly may achieve a lower Hit Factor than a competitor who shoots slightly faster with a few Charlie hits. Conversely, shooting excessively fast and dropping into Delta or incurring Misses (Mikes) or No-Shoot penalties degrades the Hit Factor catastrophically.

Prior issues in BallisticSpec:
1. **Scoring Inconsistencies**: Ad-hoc implementations risked negative points or division by zero when stage time is zero.
2. **Lack of Tactical Break-Even Insights**: Shooters had no mathematical guidance on whether taking an extra split fraction to secure an Alpha over a Charlie or taking a make-up shot on a called miss would improve or degrade their stage Hit Factor.
3. **Multi-Module Isolation**: Hit Factor calculations must be decoupled from the UI and available to both the Shot Timer history and target canvas auto-scoring.
