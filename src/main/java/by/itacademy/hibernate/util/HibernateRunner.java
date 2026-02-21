package by.itacademy.hibernate.util;

import by.itacademy.hibernate.entity.User;
import org.hibernate.Session;
import org.hibernate.SessionFactory;

public class HibernateRunner {
    public static void main(String[] args) {
        try(SessionFactory sessionFactory = HibernateUtil.buildSessionFactory();
            Session session = sessionFactory.openSession()) {
                TestDataImporter.importData(sessionFactory);
                session.beginTransaction();

                session.enableFetchProfile("withCompany");
                var user = session.get(User.class, 1L);
            System.out.println(user.getCompany().getName());

                session.getTransaction().commit();
        }
    }
}
