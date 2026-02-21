package by.itacademy.hibernate.dao;


import by.itacademy.hibernate.dto.PaymentFilter;
import by.itacademy.hibernate.entity.*;
import by.itacademy.hibernate.util.HibernateUtil;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.Predicate;
import com.querydsl.jpa.impl.JPAQuery;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.query.criteria.internal.expression.function.AggregationFunction;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static by.itacademy.hibernate.entity.QCompany.company;
import static by.itacademy.hibernate.entity.QPayment.payment;
import static by.itacademy.hibernate.entity.QUser.user;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class UserDao {

    private static final UserDao INSTANCE = new UserDao();

    /**
     * Возвращает всех сотрудников
     */
    public List<User> findAll(Session session) {
        return new JPAQuery<User>(session).select(user).from(user).fetch();

    }

    /**
     * Возвращает всех сотрудников с указанным именем
     */
    public List<User> findAllByFirstName(Session session, String firstName) {
        return new JPAQuery<User>(session).select(user).from(user)
                .where(user.personalInfo().firstname.eq(firstName)).fetch();
    }

    /**
     * Возвращает первые {limit} сотрудников, упорядоченных по дате рождения (в порядке возрастания)
     */
    public List<User> findLimitedUsersOrderedByBirthday(Session session, int limit) {
        return new JPAQuery<User>(session).select(user).from(user)
                .orderBy(new OrderSpecifier(Order.ASC, user.personalInfo().birthDate))
                .limit(limit).fetch();
    }

    /**
     * Возвращает всех сотрудников компании с указанным названием
     */
    public List<User> findAllByCompanyName(Session session, String companyName) {
        return new JPAQuery<User>(session).select(user).from(company)
                .join(company.users, user)
                .where(company.name.eq(companyName))
                .fetch();
    }

    /**
     * Возвращает все выплаты, полученные сотрудниками компании с указанными именем,
     * упорядоченные по имени сотрудника, а затем по размеру выплаты
     */
    public List<Payment> findAllPaymentsByCompanyName(Session session, String companyName) {
        return new JPAQuery<User>(session).select(payment).from(company)
                .join(company.users, user)
                .join(user.payments, payment)
                .where(company.name.eq(companyName))
                .orderBy(user.personalInfo().firstname.asc(), payment.amount.asc())
                .fetch();

        //session.createQuery("""
//                select p from User u
//                join u.payments p
//                join u.company c
//                where c.name = :companyName
//                order by u.personalInfo.firstname asc, p.amount desc
//                """, Payment.class).setParameter("companyName", companyName).getResultList();
    }

    /**
     * Возвращает среднюю зарплату сотрудника с указанными именем и фамилией
     */
    public Double findAveragePaymentAmountByFirstAndLastNames(Session session, PaymentFilter filter) {
        /*List<Predicate> predicates = new ArrayList<>();
        if (filter.getFirstName() != null)
            predicates.add(user.personalInfo().firstname.eq(filter.getFirstName()));
        if (filter.getLastName() != null)
            predicates.add(user.personalInfo().lastname.eq(filter.getLastName()));*/

        var predicate = QPredicate.builder()
                .add(filter.getFirstName(), user.personalInfo().firstname::eq)
                .add(filter.getLastName(), user.personalInfo().lastname::eq)
                .buildAnd();
        return new JPAQuery<Double>(session)
                .select(payment.amount.avg())
                .from(payment)
                .join(payment.receiver(), user)
                .where(predicate)
                .fetchOne();

//                session.createQuery("""
//                        select avg(p.amount) from User u
//                        join u.payments p
//                        where u.personalInfo.firstname = :firstName
//                        and u.personalInfo.lastname = :lastName
//                        """, Double.class).setParameter("firstName", firstName)
//                .setParameter("lastName", lastName)
//                .uniqueResult();
    }

    /**
     * Возвращает для каждой компании: название, среднюю зарплату всех её сотрудников. Компании упорядочены по названию.
     */
    public List<Tuple> findCompanyNamesWithAvgUserPaymentsOrderedByCompanyName(Session session) {
        return new JPAQuery<Tuple>(session).select(company.name, payment.amount.avg()).from(company)
                .join(company.users, user)
                .join(user.payments, payment)
                .groupBy(company.name)
                .orderBy(company.name.asc())
                .fetch();

//                session.createQuery("""
//                select c.name, avg(p.amount) from User u
//                join u.company c
//                join u.payments p
//                group by c.name
//                order by c.name asc
//                """, Object[].class).getResultList();
    }

    /**
     * Возвращает список: сотрудник (объект User), средний размер выплат, но только для тех сотрудников, чей средний размер выплат
     * больше среднего размера выплат всех сотрудников
     * Упорядочить по имени сотрудника
     */
    public List<Tuple> isItPossible(Session session) {
        return new JPAQuery<Tuple>(session)
                .select(user, payment.amount.avg())
                .from(user)
                .join(user.payments, payment)
                .groupBy(user.id)
                .having(payment.amount.avg().gt(
                        new JPAQuery<Double>(session)
                                .select(payment.amount.avg())
                                .from(payment)
                ))
                .orderBy(user.personalInfo().firstname.asc())
                .fetch();

//                session.createQuery("""
//                select u, avg(p.amount) from User u
//                join u.payments p
//                group by u
//                having avg(p.amount) > (
//                select avg(p2.amount) from Payment p2
//                )
//                order by u.personalInfo.firstname asc
//                """, Object[].class).getResultList();
    }

    // Возвращает 5 сотрудников с самой высокой средней зарплатой
    //Сортировка по убыванию средней зарплаты
    public List<Tuple> findTop5HighestPaidUsers(Session session) {
        return new JPAQuery<Tuple>(session).select(user, payment.amount.avg()).from(user)
                .join(user.payments, payment)
                .groupBy(user.id)
                .orderBy(payment.amount.avg().desc())
                .fetch();

    }

    /**
     * Возвращает компании, у которых нет ни одного сотрудника

     */
    public List<Company> findCompaniesWithoutUsers(Session session) {
        return new JPAQuery<Company>(session)
                .select(company)
                .from(company)
                .leftJoin(company.users, user)
                .where(user.id.isNull())
                .fetch();
    }

    /**
     * Возвращает сотрудников, у которых количество выплат превышает заданное число

     */
    public List<User> findUsersWithMorePaymentsThan(Session session, int minPaymentsCount) {
        return new JPAQuery<User>(session)
                .select(user)
                .from(user)
                .join(user.payments, payment)
                .groupBy(user.id)
                .having(payment.count().gt(minPaymentsCount))
                .orderBy(payment.count().desc())
                .fetch();
    }

    /**
     * Возвращает компании, у которых количество сотрудников превышает заданное число
     */
    public List<Tuple> findCompaniesWithMoreUsersThan(Session session, int minUsersCount) {
        return new JPAQuery<Tuple>(session)
                .select(company.name, user.count())
                .from(company)
                .join(company.users, user)
                .groupBy(company.id)
                .having(user.count().gt(minUsersCount))
                .orderBy(user.count().desc())
                .fetch();
    }

    public static UserDao getInstance() {
        return INSTANCE;
    }
}