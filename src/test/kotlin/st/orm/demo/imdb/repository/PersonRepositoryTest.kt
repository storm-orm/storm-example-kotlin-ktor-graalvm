package st.orm.demo.imdb.repository

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import st.orm.Scrollable
import st.orm.demo.imdb.model.Person_
import st.orm.demo.imdb.printStatements
import st.orm.repository.repository
import st.orm.template.ORMTemplate
import st.orm.test.CapturedSql.Operation
import st.orm.test.SqlCapture
import st.orm.test.StormTest

@StormTest(scripts = ["/schema.sql", "/data.sql"])
class PersonRepositoryTest {

    @Test
    fun `searchByName reads the matching people in one statement`(orm: ORMTemplate, capture: SqlCapture) {
        val personRepository = orm.repository<PersonRepository>()
        val window = capture.execute {
            personRepository.searchByName("FREEMAN", Scrollable.of(Person_.id, 10))
        }
        capture.printStatements("searchByName")
        assertEquals(1, capture.count(Operation.SELECT))
        assertEquals(listOf("Morgan Freeman"), window.content().map { it.primaryName })
    }

    @Test
    fun `findNameSuggestions ranks a name starting with the query first, then by name`(orm: ORMTemplate, capture: SqlCapture) {
        val personRepository = orm.repository<PersonRepository>()
        val suggestions = capture.execute {
            personRepository.findNameSuggestions("rob", 10)
        }
        capture.printStatements("findNameSuggestions")
        assertEquals(1, capture.count(Operation.SELECT))
        assertEquals(listOf("Robert De Niro", "Robin Wright", "Tim Robbins"), suggestions.map { it.primaryName })
    }

    @Test
    fun `findNameSuggestions matches every word at the start of a word`(orm: ORMTemplate) {
        val personRepository = orm.repository<PersonRepository>()
        fun names(query: String) =
            personRepository.findNameSuggestions(query, 10).map { it.primaryName }
        // "free" starts the second word of Morgan Freeman's name; "ree" starts no word of it.
        assertEquals(listOf("Morgan Freeman"), names("free"))
        assertEquals(listOf("Keanu Reeves"), names("ree"))
        // "niro" finds the name and "de", shorter than three letters, narrows it.
        assertEquals(listOf("Robert De Niro"), names("de niro"))
        assertEquals(emptyList<String>(), names("al niro"))
    }

    @Test
    fun `findNameSuggestions matches a query of short words as the start of the name`(orm: ORMTemplate) {
        val personRepository = orm.repository<PersonRepository>()
        fun names(query: String) =
            personRepository.findNameSuggestions(query, 10).map { it.primaryName }
        assertEquals(listOf("Keanu Reeves"), names("ke"))
        assertEquals(listOf("Al Pacino"), names("al pa"))
        // "fr" starts the second word of Morgan Freeman's name, not the name.
        assertEquals(emptyList<String>(), names("fr"))
        // One letter suggests nothing.
        assertEquals(emptyList<String>(), names("k"))
    }

    @Test
    fun `searchByName matches every word of the query in any order`(orm: ORMTemplate) {
        val personRepository = orm.repository<PersonRepository>()
        fun names(query: String) =
            personRepository.searchByName(query, Scrollable.of(Person_.id, 10))
                .content().map { it.primaryName }
        assertEquals(listOf("Keanu Reeves"), names("reeves keanu"))
        assertEquals(emptyList<String>(), names("keanu freeman"))
    }
}
